// SPDX-License-Identifier: Apache-2.0

/*
 * rild-ims transport, replacing the donor's HIDL ImsRILAdapter.
 *
 * The donor ImsRILAdapter talks to vendor.mediatek.hardware.radio@3.x::IRadio
 * over HIDL. Legacy MediaTek vendors publish no HIDL radio; the same functions
 * are reached over the rild-ims socket with the Nougat request numbering.
 *
 * Request frame: [int32 BE bodyLen][int32 LE id][int32 LE serial][params LE...]
 * (record_stream length prefix, body is a RIL parcel).
 *
 * Responses: solicited [type=0][serial][error][payload] are matched to the
 * pending RILRequest by serial; unsolicited [type=1][id][payload] are routed to
 * the inherited ImsBaseCommands registrant lists with the same payload objects
 * the donor's ImsRadioIndication produces.
 *
 * On connect the adapter goes RADIO_ON so ImsService's registerForOn fires and
 * drives turnOnIms. The app runs as uid radio, which rild-ims accepts.
 * Requests without a known vendor number answer REQUEST_NOT_SUPPORTED.
 */
package com.mediatek.ims.ril;

import android.content.Context;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.AsyncResult;
import android.os.Handler;
import android.os.Message;
import android.telephony.Rlog;
import android.util.SparseArray;

import com.android.internal.telephony.CallFailCause;
import com.android.internal.telephony.CommandException;
import com.android.internal.telephony.LastCallFailCause;
import com.android.internal.telephony.RILConstants;
import com.android.internal.telephony.UUSInfo;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;

public final class ImsRILAdapter extends ImsBaseCommands implements ImsCommandsInterface {
    private static final String LOG_TAG = "ImsRIL";

    /** rild-ims listens once persist.mtk_ims_support and persist.mtk_volte_support are 1. */
    private static final String SOCKET_NAME = "rild-ims";

    // ---- Nougat request numbers ----
    private static final int RIL_REQUEST_SET_IMS_ENABLE   = 2073;
    private static final int RIL_REQUEST_SET_VOLTE_ENABLE = 2127;
    private static final int RIL_REQUEST_SET_IMS_VOICE_ENABLE = 2129;

    /* Call control. These are the plain AOSP numbers, and that is deliberate:
     * mtk-ril.so serves them on the rild-ims socket too and marks them as
     * coming from the IMS phone ("IMS: requestDial from IMS !!",
     * "IMS: requestDial, dial_source = %d"), which is what makes it dial with
     * ATDE<number>; -- the IMS form -- instead of a CS ATD. */
    private static final int RIL_REQUEST_GET_CURRENT_CALLS = 9;
    private static final int RIL_REQUEST_DIAL               = 10;
    private static final int RIL_REQUEST_HANGUP             = 12;
    private static final int RIL_REQUEST_LAST_CALL_FAIL_CAUSE = 18;
    private static final int RIL_REQUEST_DTMF               = 24;
    private static final int RIL_REQUEST_ANSWER             = 40;
    private static final int RIL_REQUEST_SET_MUTE           = 53;
    private static final int RIL_REQUEST_DTMF_START         = 49;
    private static final int RIL_REQUEST_DTMF_STOP          = 50;
    /* MediaTek call control, Nougat numbering, as used by the stock Nougat
     * ImsService on this socket. */
    /* OEM_HOOK_STRINGS carries MediaTek's out-of-band commands; the only one
     * this port needs is DIALSOURCE_IMS, see start(). */
    private static final int RIL_REQUEST_OEM_HOOK_STRINGS   = 60;
    private static final int RIL_REQUEST_HANGUP_ALL         = 2063;
    private static final int RIL_REQUEST_FORCE_RELEASE_CALL = 2064;
    private static final int RIL_REQUEST_SET_CALL_INDICATION = 2065;
    private static final int RIL_REQUEST_RESUME_CALL        = 2088;
    private static final int RIL_REQUEST_HOLD_CALL          = 2104;

    // ---- Nougat unsolicited ids ----
    private static final int RIL_UNSOL_IMS_ENABLE_START      = 3056; // +EIMS: 1
    private static final int RIL_UNSOL_IMS_DISABLE_START     = 3057; // +EIMS: 0
    private static final int RIL_UNSOL_IMS_ENABLE_DONE       = 3027; // +EIMCFLAG: 1
    private static final int RIL_UNSOL_IMS_DISABLE_DONE      = 3028; // +EIMCFLAG: 0
    private static final int RIL_UNSOL_IMS_REGISTRATION_INFO = 3029; // +CIREGU
    private static final int RIL_UNSOL_VOLTE_EPS_NW_FEATURE_SUPPORT = 3042; // operator gate
    private static final int RIL_UNSOL_VOLTE_EPS_NW_FEATURE_INFO    = 3044;
    /* Call events. 3043 carries +ECPI and drives the call state machine; 3037
     * is +EAIC, the incoming call offer the modem holds until setCallIndication
     * answers it. Both numbers come from the stock Nougat ImsService. */
    private static final int RIL_UNSOL_INCOMING_CALL_INDICATION = 3037;
    private static final int RIL_UNSOL_CALL_INFO_INDICATION     = 3043;
    private static final int RIL_UNSOL_SIP_CALL_PROGRESS_INDICATOR = 3050;

    /*
     * Marshmallow vendor (VendorGen.MARSHMALLOW, librilmtk / mtk-ril.so behind
     * rild-ims). The Nougat numbers above stay the adapter's names; on an M
     * vendor they are translated at the socket in both directions. Numbers and
     * payloads follow the stock M ImsService of the same firmware.
     *
     * An untranslated number would be a different request there: M 2127 is
     * SET_STK_UTK_MODE, 2129 DEACTIVATE_LINK_DOWN_PDN, 2063
     * SIM_OPEN_CHANNEL_WITH_SW; M 3029 is APPLICATION_SESSION_ID_CHANGED, 3042
     * the incoming call offer. So an M vendor gets only the requests in
     * wireRequest(), and M URCs outside wireUnsol() are dropped.
     */
    private static final boolean MARSHMALLOW = com.mediatek.ims.VendorGen.MARSHMALLOW;

    /** The request number on the wire, or -1 when this vendor has none for it. */
    private static int wireRequest(int request) {
        if (!MARSHMALLOW || request < 2000) return request;   // AOSP numbers are shared
        switch (request) {
            case RIL_REQUEST_SET_IMS_ENABLE:       return 2094;
            case RIL_REQUEST_SET_VOLTE_ENABLE:     return 2139;
            case RIL_REQUEST_SET_IMS_VOICE_ENABLE: return 2141;
            case RIL_REQUEST_HANGUP_ALL:           return 2084;
            case RIL_REQUEST_FORCE_RELEASE_CALL:   return 2085;
            case RIL_REQUEST_SET_CALL_INDICATION:  return 2086;
            case RIL_REQUEST_RESUME_CALL:          return 2109;
            case RIL_REQUEST_HOLD_CALL:            return 2126;
            default:                               return -1;
        }
    }

    /** The adapter's (Nougat) number for a URC from the wire, or -1 for none. */
    private static int wireUnsol(int id) {
        if (!MARSHMALLOW) return id;
        if (id < 3000) return id;                             // AOSP numbers are shared
        switch (id) {
            case 3064: return RIL_UNSOL_IMS_ENABLE_START;
            case 3065: return RIL_UNSOL_IMS_DISABLE_START;
            case 3031: return RIL_UNSOL_IMS_ENABLE_DONE;
            case 3032: return RIL_UNSOL_IMS_DISABLE_DONE;
            case 3033: return RIL_UNSOL_IMS_REGISTRATION_INFO;
            case 3048: return RIL_UNSOL_VOLTE_EPS_NW_FEATURE_SUPPORT;
            case 3050: return RIL_UNSOL_VOLTE_EPS_NW_FEATURE_INFO;
            case 3042: return RIL_UNSOL_INCOMING_CALL_INDICATION;
            case 3049: return RIL_UNSOL_CALL_INFO_INDICATION;
            case 3057: return RIL_UNSOL_SIP_CALL_PROGRESS_INDICATOR;
            default:   return -1;
        }
    }

    /** " (wire N)" when the request goes out under another number, for the log. */
    private static String wireSuffix(int request) {
        int wire = wireRequest(request);
        return wire == request ? "" : " (wire " + wire + ")";
    }

    private static final int RESPONSE_SOLICITED   = 0;
    private static final int RESPONSE_UNSOLICITED = 1;
    private static final int MAX_FRAME = 1 << 20;

    private final OpImsCommandsInterface mOpCommands;

    // Transport state.
    private final Object mWriteLock = new Object();
    private final SparseArray<RILRequest> mRequests = new SparseArray<RILRequest>();
    private volatile LocalSocket mSocket;
    private volatile OutputStream mOut;
    private volatile DataInputStream mIn;
    private volatile boolean mShutdown;
    private Thread mReader;
    private Thread mConnector;
    /*
     * Writes go through a dedicated thread. ImsService calls turnOnIms from the
     * main thread, and a flush blocked by a busy rild event loop caused an ANR;
     * killing the process also drops rild-ims. Nothing on the main thread may
     * touch the socket.
     */
    private final java.util.concurrent.LinkedBlockingQueue<byte[]> mWriteQueue =
            new java.util.concurrent.LinkedBlockingQueue<>();
    private Thread mWriter;

    /**
     * False for an adapter that must never touch the rild-ims socket.
     *
     * rild-ims has a single listener that keeps a single client: after accept
     * it stops listening, so a second client connects but is never read and
     * never receives a URC. Only one adapter may use the socket; see
     * ImsService.isTransportEnabledFor().
     */
    private final boolean mTransportEnabled;

    public ImsRILAdapter(Context context, int instanceId) {
        this(context, instanceId, true);
    }

    public ImsRILAdapter(Context context, int instanceId, boolean transportEnabled) {
        super(context, instanceId);
        mOpCommands = new DefaultOpImsRIL(instanceId);
        mTransportEnabled = transportEnabled;
        if (!transportEnabled) {
            // Stays RADIO_UNAVAILABLE: registerForOn/registerForOff only fire on
            // a real transition, and registerForNotAvailable below does not fire
            // on the initial state, so an idle adapter notifies nobody. Requests
            // on it answer RADIO_NOT_AVAILABLE.
            Rlog.d(LOG_TAG, "rild-ims transport for phone " + instanceId
                    + " — IDLE (not the main capability phone; one socket, one client)");
            return;
        }
        Rlog.d(LOG_TAG, "rild-ims transport for phone " + instanceId + " — connecting ("
                + (MARSHMALLOW ? "Marshmallow" : "Nougat") + " vendor numbering)");
        scheduleConnect();
    }

    // ====================== rild-ims socket transport ======================

    /** Ensure a single background connector thread is (re)establishing the socket. */
    private synchronized void scheduleConnect() {
        if (!mTransportEnabled) return;
        if (mShutdown) return;
        if (mConnector != null && mConnector.isAlive()) return;
        mConnector = new Thread(this::connectLoop, "ImsRildConnect-" + mPhoneId);
        mConnector.setDaemon(true);
        mConnector.start();
    }

    /**
     * ImsBaseCommands.registerForNotAvailable() fires immediately while the
     * state is not yet available, and this transport starts RADIO_UNAVAILABLE
     * until the asynchronous connect. ImsService registers in its constructor,
     * so a spurious RADIO_NOT_AVAILABLE disabled IMS right after enabling it,
     * and the MAL restarted the volte_* daemons into a state that never
     * registers.
     *
     * Only a real ON -> UNAVAILABLE transition notifies; the base class still
     * does that from setRadioState().
     */
    @Override
    public void registerForNotAvailable(Handler h, int what, Object obj) {
        synchronized (mStateMonitor) {
            mNotAvailRegistrants.add(new android.os.Registrant(h, what, obj));
        }
    }

    private void connectLoop() {
        // 2 s, doubling up to 60 s: without the IMS properties the listener never
        // comes up and a fixed retry keeps the process awake.
        long retryMs = 2000;
        while (!mShutdown && mSocket == null) {
            LocalSocket s = new LocalSocket();
            try {
                s.connect(new LocalSocketAddress(SOCKET_NAME, LocalSocketAddress.Namespace.RESERVED));
                OutputStream out = new BufferedOutputStream(s.getOutputStream());
                DataInputStream in = new DataInputStream(s.getInputStream());
                synchronized (this) {
                    mSocket = s;
                    mOut = out;
                    mIn = in;
                    mReader = new Thread(this::readLoop, "ImsRildReader-" + mPhoneId);
                    mReader.setDaemon(true);
                    mReader.start();
                    mWriter = new Thread(this::writeLoop, "ImsRildWriter-" + mPhoneId);
                    mWriter.setDaemon(true);
                    mWriter.start();
                }
                Rlog.d(LOG_TAG, "rild-ims CONNECT_OK (phone " + mPhoneId + ")");
                // Radio is now reachable: fire registerForOn so ImsService drives turnOnIms.
                setRadioState(RadioState.RADIO_ON);
                return;
            } catch (IOException e) {
                Rlog.w(LOG_TAG, "rild-ims connect failed: " + e + " — retry in " + (retryMs / 1000) + "s"
                        + " (listener up only if persist.mtk_ims_support/volte_support=1)");
                try { s.close(); } catch (IOException ignored) { }
                try { Thread.sleep(retryMs); } catch (InterruptedException ie) { return; }
                retryMs = Math.min(retryMs * 2, 60000);
            }
        }
    }

    /**
     * A request this vendor has no number for is answered REQUEST_NOT_SUPPORTED
     * and never written (see wireRequest()).
     */
    private boolean refuseUnwired(int request, Message result) {
        if (wireRequest(request) >= 0) return false;
        Rlog.w(LOG_TAG, "request " + request + " has no number on this vendor"
                + " (Marshmallow rild-ims) -- not sent");
        if (result != null) {
            AsyncResult.forMessage(result, null,
                    CommandException.fromRilErrno(RILConstants.REQUEST_NOT_SUPPORTED));
            result.sendToTarget();
        }
        return true;
    }

    /**
     * Send a RIL request over rild-ims.
     * Frame = [int32 BE bodyLen][int32 LE request][int32 LE serial][params LE...].
     * The request goes out under its wire number (wireRequest()).
     * Int requests go through rild's dispatchInts, which reads a count first:
     * callers pass it as params[0], otherwise rild drops the request.
     */
    private void sendRilRequest(int request, Message result, int... params) {
        if (refuseUnwired(request, result)) return;
        OutputStream out = mOut;
        if (out == null) {
            Rlog.w(LOG_TAG, "sendRilRequest " + request + ": socket not connected");
            if (result != null) {
                AsyncResult.forMessage(result, null,
                        CommandException.fromRilErrno(RILConstants.RADIO_NOT_AVAILABLE));
                result.sendToTarget();
            }
            scheduleConnect();
            return;
        }
        RILRequest rr = RILRequest.obtain(request, result);
        synchronized (mRequests) {
            mRequests.put(rr.mSerial, rr);
        }
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeIntLE(body, wireRequest(request));
            writeIntLE(body, rr.mSerial);
            for (int p : params) {
                writeIntLE(body, p);
            }
            byte[] b = body.toByteArray();
            byte[] frame = new byte[4 + b.length];
            frame[0] = (byte) ((b.length >> 24) & 0xFF);
            frame[1] = (byte) ((b.length >> 16) & 0xFF);
            frame[2] = (byte) ((b.length >> 8) & 0xFF);
            frame[3] = (byte) (b.length & 0xFF);
            System.arraycopy(b, 0, frame, 4, b.length);
            mWriteQueue.put(frame);
            Rlog.d(LOG_TAG, rr.serialString() + "> " + request + wireSuffix(request)
                    + " params=" + java.util.Arrays.toString(params));
        } catch (InterruptedException e) {
            Rlog.e(LOG_TAG, "sendRilRequest " + request + " interrupted");
            synchronized (mRequests) { mRequests.remove(rr.mSerial); }
            rr.onError(RILConstants.RADIO_NOT_AVAILABLE, null);
            rr.release();
        }
    }

    /**
     * Same frame as sendRilRequest, but each parameter is written by its type:
     * Integer/Boolean as int32, String as a Parcel string. Needed for DIAL,
     * whose first parameter is the number.
     */
    private void sendRilRequestObjs(int request, Message result, Object... params) {
        if (refuseUnwired(request, result)) return;
        OutputStream out = mOut;
        if (out == null) {
            Rlog.w(LOG_TAG, "sendRilRequest " + request + ": socket not connected");
            if (result != null) {
                AsyncResult.forMessage(result, null,
                        CommandException.fromRilErrno(RILConstants.RADIO_NOT_AVAILABLE));
                result.sendToTarget();
            }
            scheduleConnect();
            return;
        }
        RILRequest rr = RILRequest.obtain(request, result);
        synchronized (mRequests) {
            mRequests.put(rr.mSerial, rr);
        }
        try {
            ByteArrayOutputStream body = new ByteArrayOutputStream();
            writeIntLE(body, wireRequest(request));
            writeIntLE(body, rr.mSerial);
            for (Object p : params) {
                if (p instanceof String) {
                    writeStringLE(body, (String) p);
                } else if (p instanceof Boolean) {
                    writeIntLE(body, ((Boolean) p) ? 1 : 0);
                } else if (p instanceof Number) {
                    writeIntLE(body, ((Number) p).intValue());
                } else if (p == null) {
                    writeIntLE(body, -1);
                } else {
                    throw new IllegalArgumentException("unsupported param " + p.getClass());
                }
            }
            byte[] b = body.toByteArray();
            byte[] frame = new byte[4 + b.length];
            frame[0] = (byte) ((b.length >> 24) & 0xFF);
            frame[1] = (byte) ((b.length >> 16) & 0xFF);
            frame[2] = (byte) ((b.length >> 8) & 0xFF);
            frame[3] = (byte) (b.length & 0xFF);
            System.arraycopy(b, 0, frame, 4, b.length);
            mWriteQueue.put(frame);
            Rlog.d(LOG_TAG, rr.serialString() + "> " + request + wireSuffix(request)
                    + " objs=" + params.length);
        } catch (InterruptedException e) {
            Rlog.e(LOG_TAG, "sendRilRequest " + request + " interrupted");
            synchronized (mRequests) { mRequests.remove(rr.mSerial); }
            rr.onError(RILConstants.RADIO_NOT_AVAILABLE, null);
            rr.release();
        }
    }

    private void writeLoop() {
        OutputStream out = mOut;
        while (out != null && out == mOut) {
            byte[] frame;
            try {
                frame = mWriteQueue.take();
            } catch (InterruptedException e) {
                return;
            }
            try {
                synchronized (mWriteLock) {
                    out.write(frame);
                    out.flush();
                }
            } catch (IOException e) {
                Rlog.e(LOG_TAG, "rild-ims write failed: " + e);
                onDisconnect();
                return;
            }
        }
    }

    private void readLoop() {
        DataInputStream in = mIn;
        try {
            while (!mShutdown && in != null) {
                int len = (in.read() << 24);
                if (len < 0) throw new EOFException();
                len |= (in.readUnsignedByte() << 16)
                        | (in.readUnsignedByte() << 8)
                        | in.readUnsignedByte();
                if (len < 4 || len > MAX_FRAME) {
                    Rlog.e(LOG_TAG, "bad rild-ims frame length " + len);
                    break;
                }
                byte[] body = new byte[len];
                in.readFully(body);
                int type = getIntLE(body, 0);
                if (type == RESPONSE_SOLICITED) {
                    int serial = getIntLE(body, 4);
                    int error = getIntLE(body, 8);
                    dispatchSolicited(serial, error, body, 12);
                } else if (type == RESPONSE_UNSOLICITED) {
                    int wireId = getIntLE(body, 4);
                    int id = wireUnsol(wireId);
                    if (id < 0) {
                        Rlog.d(LOG_TAG, "unhandled rild-ims unsol wire id=" + wireId
                                + " len=" + (body.length - 8) + " (no Nougat twin wired)");
                    } else {
                        dispatchUnsol(id, body, 8);
                    }
                } else {
                    Rlog.w(LOG_TAG, "rild-ims frame type=" + type + " (unknown)");
                }
            }
        } catch (EOFException eof) {
            Rlog.d(LOG_TAG, "rild-ims EOF");
        } catch (IOException e) {
            if (!mShutdown) Rlog.e(LOG_TAG, "rild-ims reader IO: " + e);
        }
        onDisconnect();
    }

    private void dispatchSolicited(int serial, int error, byte[] body, int off) {
        RILRequest rr;
        synchronized (mRequests) {
            rr = mRequests.get(serial);
            mRequests.remove(serial);
        }
        if (rr == null) {
            Rlog.w(LOG_TAG, "solicited response for unknown serial " + serial);
            return;
        }
        Rlog.d(LOG_TAG, rr.serialString() + "< " + rr.mRequest + " error=" + error);
        if (error == 0) {
            if (rr.mResult != null) {
                Object result = null;
                if (rr.mRequest == RIL_REQUEST_LAST_CALL_FAIL_CAUSE) {
                    result = parseLastCallFailCause(body, off);
                }
                AsyncResult.forMessage(rr.mResult, result, null);
                rr.mResult.sendToTarget();
            }
        } else {
            rr.onError(error, null);
        }
        rr.release();
    }

    /**
     * Route an unsolicited event to the inherited ImsBaseCommands registrant list.
     * The int[] each carries matches the donor`s own ImsRadioIndication so the
     * object ImsService reads is exactly what it expects.
     */
    private void dispatchUnsol(int id, byte[] body, int off) {
        switch (id) {
            case RIL_UNSOL_IMS_ENABLE_START:
                notify(mImsEnableStartRegistrants, new int[] { mPhoneId }, "IMS_ENABLE_START");
                break;
            case RIL_UNSOL_IMS_DISABLE_START:
                notify(mImsDisableStartRegistrants, new int[] { mPhoneId }, "IMS_DISABLE_START");
                break;
            case RIL_UNSOL_IMS_ENABLE_DONE:
                notify(mImsEnableDoneRegistrants, new int[] { mPhoneId }, "IMS_ENABLE_DONE");
                break;
            case RIL_UNSOL_IMS_DISABLE_DONE:
                notify(mImsDisableDoneRegistrants, new int[] { mPhoneId }, "IMS_DISABLE_DONE");
                break;
            case RIL_UNSOL_IMS_REGISTRATION_INFO: {
                // Wire payload is a RIL int array [count][v0][v1]..., here
                // {reg_info, ext_info, socket_id}. ImsService needs
                // [0]=reg_info, [1]=ext_info.
                int[] v = readIntArray(body, off);
                int status = v.length > 0 ? v[0] : 0;
                int capability = v.length > 1 ? v[1] : 0;
                notify(mImsRegistrationInfoRegistrants,
                        new int[] { status, capability, mPhoneId },
                        "IMS_REGISTRATION_INFO reg=" + status + " cap=" + capability);
                break;
            }
            case RIL_UNSOL_CALL_INFO_INDICATION: {
                // +ECPI. msg_type semantics (donor ImsServiceCallTracker):
                // 0 = MT setup, 130 = call id assigned for MO, 2 = alerting,
                // 131 = held, 132 = active, 133 = disconnected.
                String[] info = readStringArray(body, off);
                notify(mCallInfoRegistrants, info,
                        "CALL_INFO n=" + info.length
                        + (info.length > 1 ? " id=" + info[0] + " type=" + info[1] : ""));
                break;
            }
            case RIL_UNSOL_INCOMING_CALL_INDICATION: {
                // +EAIC {callId, number, type, callMode, seqNo, redirect, to}.
                // The last two are optional and rild passes only what the modem
                // sent, but the donor's sendIncomingCallIndication() reads [6]
                // unconditionally. Pad to the donor contract.
                String[] raw = readStringArray(body, off);
                String[] inc = raw.length >= 7 ? raw : java.util.Arrays.copyOf(raw, 7);
                notify(mIncomingCallIndicationRegistrants, inc,
                        "INCOMING_CALL n=" + raw.length);
                break;
            }
            case RIL_UNSOL_SIP_CALL_PROGRESS_INDICATOR: {
                String[] prog;
                if (MARSHMALLOW) {
                    // +ESIPCPI: <call_id>,<dir>,<SIP_msg_type>,<method>,<response_code>
                    // [,<reason_text>]. The M vendor sends an int array; the donor
                    // wants strings and reads up to [6]: same order, no reason text.
                    int[] v = readIntArray(body, off);
                    prog = new String[Math.max(v.length, 7)];
                    for (int i = 0; i < prog.length; i++) {
                        prog[i] = i < v.length ? Integer.toString(v[i]) : "";
                    }
                    if (v.length < 5) {
                        // SipMessage parses [1]..[4]; drop rather than crash the process.
                        Rlog.w(LOG_TAG, "SIP_CALL_PROGRESS with " + v.length + " ints -- dropped");
                        break;
                    }
                } else {
                    prog = readStringArray(body, off);
                }
                notify(mCallProgressIndicatorRegistrants, prog,
                        "SIP_CALL_PROGRESS n=" + prog.length);
                break;
            }
            case RIL_UNSOL_VOLTE_EPS_NW_FEATURE_SUPPORT:
            case RIL_UNSOL_VOLTE_EPS_NW_FEATURE_INFO: {
                // Operator gate ("IMS voice over PS"): surface it, no registrant needed here.
                int[] nv = readIntArray(body, off);
                int nwimsvops = nv.length > 0 ? nv[0] : -1;
                Rlog.d(LOG_TAG, "OPERATOR GATE unsol " + id + " nwimsvops=" + nwimsvops
                        + " (1=network offers IMS voice over PS)");
                break;
            }
            default:
                Rlog.d(LOG_TAG, "unhandled rild-ims unsol id=" + id
                        + " len=" + (body.length - off) + " (not wired this cycle)");
                break;
        }
    }

    /**
     * Decode a RIL int array: [int32 count][int32 value]*count. A frame that
     * carries bare values (no count) is tolerated by sanity-checking the count
     * against the bytes actually present.
     */
    /** RIL parcel string: [int32 chars][UTF-16LE][NUL], padded to four bytes. */
    private static String readStringLE(byte[] b, int[] off) {
        if (off[0] + 4 > b.length) return null;
        int n = getIntLE(b, off[0]); off[0] += 4;
        if (n < 0) return null;
        int bytes = (n + 1) * 2;
        if (off[0] + bytes > b.length) return null;
        StringBuilder sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            sb.append((char) ((b[off[0] + i * 2] & 0xFF) | ((b[off[0] + i * 2 + 1] & 0xFF) << 8)));
        }
        off[0] += bytes;
        while ((off[0] & 3) != 0) off[0]++;   // field padding
        return sb.toString();
    }

    /** RIL parcel string array: [int32 count][string]*count. */
    private static String[] readStringArray(byte[] body, int off) {
        if (body.length - off < 4) return new String[0];
        int[] cur = new int[] { off };
        int count = getIntLE(body, cur[0]); cur[0] += 4;
        if (count < 0 || count > 64) return new String[0];
        String[] out = new String[count];
        for (int i = 0; i < count; i++) out[i] = readStringLE(body, cur);
        return out;
    }

    private static int[] readIntArray(byte[] body, int off) {
        int avail = (body.length - off) / 4;
        if (avail <= 0) return new int[0];
        int count = getIntLE(body, off);
        if (count >= 0 && count <= avail - 1) {
            int[] out = new int[count];
            for (int i = 0; i < count; i++) out[i] = getIntLE(body, off + 4 + i * 4);
            return out;
        }
        int[] out = new int[avail];
        for (int i = 0; i < avail; i++) out[i] = getIntLE(body, off + i * 4);
        return out;
    }

    private void notify(android.os.RegistrantList list, Object ret, String what) {
        Rlog.d(LOG_TAG, "unsol " + what + " -> notify " + (list == null ? 0 : list.size()));
        if (list != null) {
            list.notifyRegistrants(new AsyncResult(null, ret, null));
        }
    }

    private void notify(android.os.RegistrantList list, int[] ret, String what) {
        Rlog.d(LOG_TAG, "unsol " + what + " -> notify " + (list == null ? 0 : list.size()));
        if (list != null) {
            list.notifyRegistrants(new AsyncResult(null, ret, null));
        }
    }

    private synchronized void onDisconnect() {
        if (mSocket == null) return;
        Rlog.w(LOG_TAG, "rild-ims disconnected — failing pending requests");
        try { mSocket.close(); } catch (IOException ignored) { }
        mSocket = null;
        mOut = null;
        mIn = null;
        synchronized (mRequests) {
            for (int i = 0; i < mRequests.size(); i++) {
                RILRequest rr = mRequests.valueAt(i);
                rr.onError(RILConstants.RADIO_NOT_AVAILABLE, null);
                rr.release();
            }
            mRequests.clear();
        }
        setRadioState(RadioState.RADIO_UNAVAILABLE);
        scheduleConnect();
    }

    /**
     * Android Parcel string encoding, which is what the RIL wire format uses:
     * [int32 char count][UTF-16LE chars][UTF-16LE NUL], padded to four bytes.
     * A null string is a bare -1 -- writing an empty string instead makes the
     * vendor dial an empty number, so the distinction matters.
     */
    private static void writeStringLE(ByteArrayOutputStream b, String v) {
        if (v == null) {
            writeIntLE(b, -1);
            return;
        }
        writeIntLE(b, v.length());
        for (int i = 0; i < v.length(); i++) {
            char c = v.charAt(i);
            b.write(c & 0xFF);
            b.write((c >> 8) & 0xFF);
        }
        b.write(0); b.write(0);                 // terminating NUL
        int written = 4 + (v.length() + 1) * 2; // pad the whole field to 4
        while ((written & 3) != 0) { b.write(0); written++; }
    }

    private static void writeIntLE(ByteArrayOutputStream b, int v) {
        b.write(v & 0xFF);
        b.write((v >> 8) & 0xFF);
        b.write((v >> 16) & 0xFF);
        b.write((v >> 24) & 0xFF);
    }

    private static int getIntLE(byte[] b, int o) {
        return (b[o] & 0xFF) | ((b[o + 1] & 0xFF) << 8)
                | ((b[o + 2] & 0xFF) << 16) | ((b[o + 3] & 0xFF) << 24);
    }

    /**
     * The donor's ImsCallSessionProxy reads LastCallFailCause.causeCode from the
     * result of every IMS call teardown, so never deliver a null result. The
     * vendor answers either [1][cause] (responseInts) or [cause][vendor string].
     */
    private static LastCallFailCause parseLastCallFailCause(byte[] body, int off) {
        LastCallFailCause cause = new LastCallFailCause();
        cause.causeCode = CallFailCause.NORMAL_CLEARING;
        int avail = (body == null) ? 0 : body.length - off;
        if (avail == 8 && getIntLE(body, off) == 1) {
            cause.causeCode = getIntLE(body, off + 4);
        } else if (avail >= 4) {
            cause.causeCode = getIntLE(body, off);
        }
        return cause;
    }

    /**
     * Fail an unsupported request: a caller that passed a Message gets
     * REQUEST_NOT_SUPPORTED so its handler runs; otherwise it is logged.
     */
    private void notImplemented(String what, Message result) {
        Rlog.w(LOG_TAG, "Stub: " + what + " not implemented (no vendor transport)");
        if (result != null) {
            AsyncResult.forMessage(result, null,
                    CommandException.fromRilErrno(RILConstants.REQUEST_NOT_SUPPORTED));
            result.sendToTarget();
        }
    }

    /**
     * Not a stub: the donor's default operator extension needs no vendor
     * transport.
     */
    @Override
    public OpImsCommandsInterface getOpCommandsInterface() {
        return mOpCommands;
    }

    @Override
    public void dial(String address, int clirMode, UUSInfo uusInfo, Message result) {
        // UUS is not carried: the vendor's own IMS dial path ignores it and the
        // donor never populates it on this platform.
        dial(address, clirMode, result);
    }

    @Override
    public void dial(String address, int clirMode, Message result) {
        // DIAL wire format: [string address][int32 clir][int32 uusPresent=0].
        Rlog.d(LOG_TAG, "dial over IMS, clir=" + clirMode);
        sendRilRequestObjs(RIL_REQUEST_DIAL, result, address, clirMode, 0);
    }

    @Override
    public void pullCall(String target, boolean isVideoCall, Message result) {
        notImplemented("pullCall", result);
    }

    @Override
    public void sendDtmf(char c, Message result) {
        sendRilRequestObjs(RIL_REQUEST_DTMF, result, String.valueOf(c));
    }

    @Override
    public void startDtmf(char c, Message result) {
        sendRilRequestObjs(RIL_REQUEST_DTMF_START, result, String.valueOf(c));
    }

    @Override
    public void stopDtmf(Message result) {
        sendRilRequest(RIL_REQUEST_DTMF_STOP, result);
    }

    @Override
    public void getProvisionValue(String provisionStr, Message response) {
        notImplemented("getProvisionValue", response);
    }

    @Override
    public void setProvisionValue(String provisionStr, String provisionValue, Message response) {
        notImplemented("setProvisionValue", response);
    }

    @Override
    public void setImsCfg(int[] params, Message response) {
        notImplemented("setImsCfg", response);
    }

    @Override
    public void turnOnImsVideo(Message response) {
        notImplemented("turnOnImsVideo", response);
    }

    @Override
    public void turnOffImsVideo(Message response) {
        notImplemented("turnOffImsVideo", response);
    }

    @Override
    public void turnOnImsVoice(Message response) {
        // 2129 SET_IMS_VOICE_ENABLE, body [count=1][value=1]
        sendRilRequest(RIL_REQUEST_SET_IMS_VOICE_ENABLE, response, 1, 1);
    }

    @Override
    public void turnOffImsVoice(Message response) {
        sendRilRequest(RIL_REQUEST_SET_IMS_VOICE_ENABLE, response, 1, 0);
    }

    @Override
    public void turnOnViwifi(Message response) {
        notImplemented("turnOnViwifi", response);
    }

    @Override
    public void turnOffViwifi(Message response) {
        notImplemented("turnOffViwifi", response);
    }

    @Override
    public void turnOnRcsUa(Message response) {
        notImplemented("turnOnRcsUa", response);
    }

    @Override
    public void turnOffRcsUa(Message response) {
        notImplemented("turnOffRcsUa", response);
    }

    @Override
    public void turnOnVilte(Message response) {
        notImplemented("turnOnVilte", response);
    }

    @Override
    public void turnOffVilte(Message response) {
        notImplemented("turnOffVilte", response);
    }

    @Override
    public void turnOnVolte(Message response) {
        // 2127 SET_VOLTE_ENABLE, body [count=1][value=1]
        sendRilRequest(RIL_REQUEST_SET_VOLTE_ENABLE, response, 1, 1);
    }

    @Override
    public void turnOffVolte(Message response) {
        sendRilRequest(RIL_REQUEST_SET_VOLTE_ENABLE, response, 1, 0);
    }

    @Override
    public void turnOffWfc(Message response) {
        notImplemented("turnOffWfc", response);
    }

    @Override
    public void turnOnWfc(Message response) {
        notImplemented("turnOnWfc", response);
    }

    @Override
    public void turnOffIms(Message response) {
        sendRilRequest(RIL_REQUEST_SET_IMS_ENABLE, response, 1, 0);
    }

    @Override
    public void turnOnIms(Message response) {
        // 2073 SET_IMS_ENABLE, body [count=1][value=1]
        sendRilRequest(RIL_REQUEST_SET_IMS_ENABLE, response, 1, 1);
    }

    @Override
    public void deregisterIms(Message response) {
        notImplemented("deregisterIms", response);
    }

    @Override
    public void setMute(boolean enableMute, Message response) {
        sendRilRequest(RIL_REQUEST_SET_MUTE, response, 1, enableMute ? 1 : 0);
    }

    @Override
    public void start(String callee, int clirMode, boolean isEmergency, boolean isVideoCall, Message response) {
        // ImsCallSessionProxy starts every outgoing call here. Only the plain
        // dial has a known number on this vendor; video and emergency stay
        // unimplemented and the framework falls back to CS for them.
        if (isVideoCall) {
            notImplemented("start (video call)", response);
        } else if (isEmergency) {
            notImplemented("start (emergency call)", response);
        } else {
            dialAsImsCall(callee, clirMode, response);
        }
    }

    /**
     * A bare DIAL is not enough to place an IMS call: the vendor's requestDial
     * only emits the IMS dial when its dial_source global is 1, otherwise it
     * sends a plain ATD over CS and leaves the IMS session hanging.
     *
     * The global is set only by an OEM_HOOK_STRINGS carrying DIALSOURCE_IMS and
     * is cleared when the call ends, so it is sent before every dial, and the
     * dial waits for its answer: hook and dial can land on different command
     * proxies.
     */
    private void dialAsImsCall(final String address, final int clirMode,
            final Message result) {
        Handler dialAfterHook = new Handler(android.os.Looper.getMainLooper()) {
            @Override
            public void handleMessage(Message msg) {
                AsyncResult ar = (AsyncResult) msg.obj;
                if (ar != null && ar.exception != null) {
                    // Dial anyway: a CS call is better than no call.
                    Rlog.w(LOG_TAG, "DIALSOURCE_IMS rejected: " + ar.exception);
                }
                dial(address, clirMode, result);
            }
        };
        Rlog.d(LOG_TAG, "marking the call as IMS (DIALSOURCE_IMS)");
        // Exactly two strings: the vendor ignores the hook unless the array
        // length is 2, and only compares the first one. The second carries the
        // phone id.
        sendRilRequestObjs(RIL_REQUEST_OEM_HOOK_STRINGS, dialAfterHook.obtainMessage(1),
                2, "DIALSOURCE_IMS", String.valueOf(mPhoneId));
    }

    @Override
    public void startConference(String[] participants, int clirMode, boolean isVideoCall, Message response) {
        notImplemented("startConference", response);
    }

    @Override
    public void explicitCallTransfer(Message response) {
        notImplemented("explicitCallTransfer", response);
    }

    @Override
    public void unattendedCallTransfer(String number, int type, Message response) {
        notImplemented("unattendedCallTransfer", response);
    }

    @Override
    public void hangup(int callId, Message response) {
        // HANGUP: [int32 count=1][int32 callId].
        sendRilRequest(RIL_REQUEST_HANGUP, response, 1, callId);
    }

    @Override
    public void hangup(int callId, int reason, Message response) {
        // The donor sends HANGUP_WITH_REASON, which has no known number on this
        // vendor. The reason is logged and dropped; the call still ends with the
        // vendor's default cause.
        Rlog.d(LOG_TAG, "hangup callId=" + callId + " reason=" + reason
                + " (reason not carried on this vendor)");
        hangup(callId, response);
    }

    @Override
    public void reject(int callId, int reason) {
        hangup(callId, reason, null);
    }

    @Override
    public void terminate(int callId, int reason) {
        hangup(callId, reason, null);
    }

    @Override
    public void conference(Message response) {
        notImplemented("conference", response);
    }

    @Override
    public void resume(int callId, Message response) {
        sendRilRequest(RIL_REQUEST_RESUME_CALL, response, 1, callId);
    }

    @Override
    public void hangupAllCall(Message response) {
        sendRilRequest(RIL_REQUEST_HANGUP_ALL, response);
    }

    @Override
    public void getLastCallFailCause(Message response) {
        sendRilRequest(RIL_REQUEST_LAST_CALL_FAIL_CAUSE, response);
    }

    @Override
    public void removeParticipant(int confCallId, String participant, Message response) {
        notImplemented("removeParticipant", response);
    }

    @Override
    public void inviteParticipant(int confCallId, String addressToAdd, int callIdToAdd, Message response) {
        notImplemented("inviteParticipant", response);
    }

    @Override
    public void swap(Message result) {
        notImplemented("swap", result);
    }

    @Override
    public void sendUSSI(int action, String ussiString, Message response) {
        notImplemented("sendUSSI", response);
    }

    @Override
    public void cancelPendingUssi(Message response) {
        notImplemented("cancelPendingUssi", response);
    }

    @Override
    public void vtDial(String address, int clirMode, UUSInfo uusInfo, Message response) {
        notImplemented("vtDial", response);
    }

    @Override
    public void setEccServiceCategory(int serviceCategory, Message response) {
        notImplemented("setEccServiceCategory", response);
    }

    @Override
    public void conferenceDial(String[] participants, int clirMode, boolean isVideoCall, Message result) {
        notImplemented("conferenceDial", result);
    }

    @Override
    public void emergencyDial(String address, int clirMode, UUSInfo uusInfo, Message response) {
        notImplemented("emergencyDial", response);
    }

    @Override
    public void hold(int callId, Message response) {
        sendRilRequest(RIL_REQUEST_HOLD_CALL, response, 1, callId);
    }

    @Override
    public void setCallIndication(int mode, int callId, int seqNum, int cause) {
        setCallIndication(mode, callId, seqNum, cause, null);
    }

    @Override
    public void setCallIndication(int mode, int callId, int seqNum, int cause, Message response) {
        // The modem holds the incoming call until this answers with the same
        // call id and sequence number. Nougat takes three ints; the donor's
        // cause has no slot and is dropped.
        Rlog.d(LOG_TAG, "setCallIndication mode=" + mode + " id=" + callId + " seq=" + seqNum);
        sendRilRequest(RIL_REQUEST_SET_CALL_INDICATION, response, 3, mode, callId, seqNum);
    }

    @Override
    public void deregisterImsWithCause(int cause, Message response) {
        notImplemented("deregisterImsWithCause", response);
    }

    @Override
    public void acceptVideoCall(int videoMode, int callId, Message response) {
        notImplemented("acceptVideoCall", response);
    }

    @Override
    public void accept(Message response) {
        sendRilRequest(RIL_REQUEST_ANSWER, response);
    }

    @Override
    public void responseBearerActivationDone(int aid, int status, Message response) {
        notImplemented("responseBearerActivationDone", response);
    }

    @Override
    public void responseBearerDeactivationDone(int aid, int status, Message response) {
        notImplemented("responseBearerDeactivationDone", response);
    }

    @Override
    public void setImsBearerNotification(int enable, Message response) {
        notImplemented("setImsBearerNotification", response);
    }

    @Override
    public void forceHangup(int callId, Message response) {
        sendRilRequest(RIL_REQUEST_FORCE_RELEASE_CALL, response, 1, callId);
    }

    @Override
    public void forceHangup(int callId, int reason) {
        Rlog.d(LOG_TAG, "forceHangup callId=" + callId + " reason=" + reason
                + " (reason not carried on this vendor)");
        forceHangup(callId, null);
    }

    @Override
    public void setImsRtpInfo(int pdnId, int networkId, int timer, Message response) {
        notImplemented("setImsRtpInfo", response);
    }

    @Override
    public void requestExitEmergencyCallbackMode(Message response) {
        notImplemented("requestExitEmergencyCallbackMode", response);
    }

    @Override
    public void setImsRegistrationReport(Message response) {
        notImplemented("setImsRegistrationReport", response);
    }

    @Override
    public void sendWfcProfileInfo(int wfcPreference, Message response) {
        notImplemented("sendWfcProfileInfo", response);
    }

    @Override
    public void queryFacilityLock(String facility, String password, int serviceClass, Message response) {
        notImplemented("queryFacilityLock", response);
    }

    @Override
    public void queryFacilityLockForApp(String facility, String password, int serviceClass, String appId, Message response) {
        notImplemented("queryFacilityLockForApp", response);
    }

    @Override
    public void setFacilityLock(String facility, boolean lockState, String password, int serviceClass, Message response) {
        notImplemented("setFacilityLock", response);
    }

    @Override
    public void setFacilityLockForApp(String facility, boolean lockState, String password, int serviceClass, String appId, Message response) {
        notImplemented("setFacilityLockForApp", response);
    }

    @Override
    public void setCallForward(int action, int cfReason, int serviceClass, String number, int timeSeconds, Message response) {
        notImplemented("setCallForward", response);
    }

    @Override
    public void queryCallForwardStatus(int cfReason, int serviceClass, String number, Message response) {
        notImplemented("queryCallForwardStatus", response);
    }

    @Override
    public void queryCallWaiting(int serviceClass, Message response) {
        notImplemented("queryCallWaiting", response);
    }

    @Override
    public void setCallWaiting(boolean enable, int serviceClass, Message response) {
        notImplemented("setCallWaiting", response);
    }

    @Override
    public void getCLIR(Message result) {
        notImplemented("getCLIR", result);
    }

    @Override
    public void setCLIR(int clirMode, Message result) {
        notImplemented("setCLIR", result);
    }

    @Override
    public void queryCLIP(Message response) {
        notImplemented("queryCLIP", response);
    }

    @Override
    public void setCLIP(int enable, Message result) {
        notImplemented("setCLIP", result);
    }

    @Override
    public void getCOLR(Message result) {
        notImplemented("getCOLR", result);
    }

    @Override
    public void setCOLR(int presentation, Message result) {
        notImplemented("setCOLR", result);
    }

    @Override
    public void getCOLP(Message result) {
        notImplemented("getCOLP", result);
    }

    @Override
    public void setCOLP(int enable, Message result) {
        notImplemented("setCOLP", result);
    }

    @Override
    public void queryCallForwardInTimeSlotStatus(int cfReason, int serviceClass, Message result) {
        notImplemented("queryCallForwardInTimeSlotStatus", result);
    }

    @Override
    public void setCallForwardInTimeSlot(int action, int cfReason, int serviceClass, String number, int timeSeconds, long[] timeSlot, Message result) {
        notImplemented("setCallForwardInTimeSlot", result);
    }

    @Override
    public void getXcapStatus(Message result) {
        notImplemented("getXcapStatus", result);
    }

    @Override
    public void resetSuppServ(Message result) {
        notImplemented("resetSuppServ", result);
    }

    @Override
    public void setupXcapUserAgentString(String userAgent, Message result) {
        notImplemented("setupXcapUserAgentString", result);
    }

    @Override
    public void runGbaAuthentication(String nafFqdn, String nafSecureProtocolId, boolean forceRun, int netId, Message response) {
        notImplemented("runGbaAuthentication", response);
    }

    @Override
    public void setVoiceDomainPreference(int vdp, Message response) {
        notImplemented("setVoiceDomainPreference", response);
    }

    @Override
    public void sendSms(int token, int messageRef, String format, String smsc, boolean isRetry, byte[] pdu, Message response) {
        notImplemented("sendSms", response);
    }

    @Override
    public void acknowledgeLastIncomingGsmSms(boolean success, int cause, Message response) {
        notImplemented("acknowledgeLastIncomingGsmSms", response);
    }

    @Override
    public void acknowledgeLastIncomingCdmaSmsEx(boolean success, int cause, Message response) {
        notImplemented("acknowledgeLastIncomingCdmaSmsEx", response);
    }

    @Override
    public void getProvisionValue(int phoneid, String provisionStr, Message response) {
        notImplemented("getProvisionValue", response);
    }

    @Override
    public void setProvisionValue(int phoneid, String provisionStr, String provisionValue, Message response) {
        notImplemented("setProvisionValue", response);
    }

    @Override
    public void sendWfcProfileInfo(int phoneid, int wfcPreference, Message response) {
        notImplemented("sendWfcProfileInfo", response);
    }

    @Override
    public void responseBearerActivationDone(int phoneid, int aid, int status) {
        notImplemented("responseBearerActivationDone", null);
    }

    @Override
    public void responseBearerDeactivationDone(int phoneid, int aid, int status) {
        notImplemented("responseBearerDeactivationDone", null);
    }

    @Override
    public void setImsBearerNotification(int phoneid, int enable) {
        notImplemented("setImsBearerNotification", null);
    }

    @Override
    public void start(String callee, int clirMode, boolean isEmergency, boolean isVideoCall, int phoneid, Message response) {
        start(callee, clirMode, isEmergency, isVideoCall, response);
    }

    @Override
    public void startConference(String[] participants, int clirMode, boolean isVideoCall, int phoneid, Message response) {
        notImplemented("startConference", response);
    }

    @Override
    public void acceptVideoCall(int videoMode, int callId) {
        notImplemented("acceptVideoCall", null);
    }

    @Override
    public void accept() {
        accept(null);
    }

    @Override
    public void reject(int callId) {
        hangup(callId, null);
    }

    @Override
    public void forceHangup(int callId) {
        forceHangup(callId, null);
    }

    @Override
    public void terminate(int callId) {
        hangup(callId, null);
    }

    @Override
    public void getLastCallFailCause(int phoneid, Message response) {
        getLastCallFailCause(response); // phoneId selected by the adapter instance
    }

    @Override
    public void setImsCfg(int[] params, int phoneid, Message response) {
        notImplemented("setImsCfg", response);
    }

    @Override
    public void setModemImsCfg(String keys, String values, int type, Message response) {
        notImplemented("setModemImsCfg", response);
    }

    @Override
    public void setImsRegistrationReport(int phoneid, Message response) {
        notImplemented("setImsRegistrationReport", response);
    }

    @Override
    public void turnOffIms(int phoneid, Message response) {
        turnOffIms(response); // single-4G-DSDS: phoneId selected by the adapter instance
    }

    @Override
    public void turnOnIms(int phoneid, Message response) {
        turnOnIms(response);
    }

    @Override
    public void merge(Message response) {
        notImplemented("merge", response);
    }

    @Override
    public void setImsCfgFeatureValue(int featureId, int network, int value, int isLast, Message response) {
        notImplemented("setImsCfgFeatureValue", response);
    }

    @Override
    public void getImsCfgFeatureValue(int featureId, int network, Message response) {
        notImplemented("getImsCfgFeatureValue", response);
    }

    @Override
    public void setImsCfgProvisionValue(int configId, String value, Message response) {
        notImplemented("setImsCfgProvisionValue", response);
    }

    @Override
    public void getImsCfgProvisionValue(int configId, Message response) {
        notImplemented("getImsCfgProvisionValue", response);
    }

    @Override
    public void setImsCfgResourceCapValue(int featureId, int value, Message response) {
        notImplemented("setImsCfgResourceCapValue", response);
    }

    @Override
    public void getImsCfgResourceCapValue(int featureId, Message response) {
        notImplemented("getImsCfgResourceCapValue", response);
    }
}
