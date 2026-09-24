// SPDX-License-Identifier: Apache-2.0

/*
 * Socket transport for the donor's IImsa proxy on legacy MediaTek vendors.
 *
 * The donor talks to the vendor IMS manager (IMSM, inside mtkmal) over
 * vendor.mediatek.hardware.imsa@1.0::IImsa. Legacy vendors expose the same
 * channel as /dev/socket/volte_imsm. The donor's ImsAdapter only calls
 * getService(), linkToDeath(), setResponseFunctions() and writeEvent();
 * the remaining IImsa methods are logged no-ops.
 *
 * Wire format, as used by the stock ImsService (ImsAdapter$VaSocketIO):
 *     [int32 LE requestId][int32 LE length][length bytes]
 * The Va message bodies (VaConstants) are the same as in the donor, so this
 * class only moves the bytes.
 */
package com.mediatek.ims.port;

import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import android.os.IHwBinder;
import android.os.RemoteException;
import android.util.Log;

import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;

import vendor.mediatek.hardware.imsa.V1_0.IImsa;
import vendor.mediatek.hardware.imsa.V1_0.IImsaIndication;

/**
 * LocalSocket-backed implementation of the vendor IImsa channel.
 *
 * One instance owns one connection to /dev/socket/volte_imsm and one reader
 * thread.  The donor caches the proxy (ImsAdapter#getImsaProxy returns early if
 * non-null), so there is exactly one of these until the socket dies.
 */
public final class ImsaChannel implements IImsa {

    private static final String TAG = "ImsaChannel";

    /** The Nougat socket that carries the Pie "imsa" HIDL channel. */
    private static final String SOCKET_NAME = "volte_imsm";

    /** Sanity ceiling for a frame length read off the wire (VaEvent max is 40960). */
    private static final int MAX_FRAME = 1 << 20;

    /** One per channel instance, so the log can tell a stale channel from a live one. */
    private static final java.util.concurrent.atomic.AtomicInteger sIdGen =
            new java.util.concurrent.atomic.AtomicInteger();

    private final int mId = sIdGen.incrementAndGet();
    private final LocalSocket mSocket;
    private final OutputStream mOut;
    private final DataInputStream mIn;
    private final Object mWriteLock = new Object();

    private volatile IImsaIndication mIndication;
    private volatile IHwBinder.DeathRecipient mDeathRecipient;
    private volatile long mDeathCookie;
    private volatile boolean mClosed;
    private Thread mReader;

    private ImsaChannel() throws IOException {
        mSocket = new LocalSocket();
        mSocket.connect(new LocalSocketAddress(SOCKET_NAME, LocalSocketAddress.Namespace.RESERVED));
        try {
            mSocket.setSendBufferSize(512); // matches stock VaSocketIO
        } catch (IOException ignored) {
            // Not fatal; the default buffer works too.
        }
        mOut = new BufferedOutputStream(mSocket.getOutputStream(), 4096);
        mIn = new DataInputStream(mSocket.getInputStream());
        Log.d("@M_[" + TAG + "]", "ch=" + mId + " connected to /dev/socket/" + SOCKET_NAME);
        sLast = this;
    }

    /** Most recently opened channel, the one ImsAdapter is using. */
    private static volatile ImsaChannel sLast;

    /**
     * Debug helper: re-send an empty event (default 900003 ENABLE_IND) on the
     * live channel. volte_imsm answers a repeated ENABLE_IND by re-checking the
     * SIM, which replays the SIM-ready -> UA -> bearer-request path without
     * restarting the volte_* daemons.
     */
    public static boolean debugWriteEvent(int requestId) {
        ImsaChannel ch = sLast;
        if (ch == null) {
            Log.w("@M_[" + TAG + "]", "debugWriteEvent id=" + requestId + ": no channel open");
            return false;
        }
        try {
            ch.writeEvent(requestId, 0, new ArrayList<Byte>());
            return true;
        } catch (RemoteException e) {
            Log.w("@M_[" + TAG + "]", "debugWriteEvent id=" + requestId + " failed: " + e);
            return false;
        }
    }

    /**
     * Factory for the donor's IImsa.getService("imsa") call. Returns null on
     * failure so the donor keeps its retry behaviour; mtkmal owns volte_imsm
     * from early boot, so a connect failure normally means mtkmal is down.
     */
    public static IImsa openOrNull(String serviceName) {
        try {
            ImsaChannel ch = new ImsaChannel();
            Log.d("@M_[" + TAG + "]", "ch=" + ch.mId + " IImsa.getService(" + serviceName
                    + ") -> volte_imsm socket");
            return ch;
        } catch (IOException e) {
            Log.w("@M_[" + TAG + "]", "connect to volte_imsm failed: " + e
                    + " (mtkmal down? donor will retry)");
            return null;
        }
    }

    // ------------------------------------------------------------------ IImsa

    /**
     * The donor passes its ImsAdapter.ImsaIndication here. Every frame read from
     * the socket is delivered to indication.readEvent(list, requestId, length).
     */
    @Override
    public void setResponseFunctions(IImsaIndication indication) throws RemoteException {
        mIndication = indication;
        synchronized (this) {
            if (mReader == null) {
                mReader = new Thread(this::readLoop, "ImsaReader");
                mReader.setDaemon(true);
                mReader.start();
                Log.d("@M_[" + TAG + "]", "ch=" + mId + " setResponseFunctions: reader started");
            }
        }
    }

    /**
     * Writes one frame. Serialized so concurrent events never interleave.
     */
    @Override
    public void writeEvent(int requestId, int length, ArrayList<Byte> data) throws RemoteException {
        // Log the attempt before making it, so a write that throws still
        // leaves a trace.
        Log.d("@M_[" + TAG + "]", "writeEvent enter id=" + requestId + " len=" + length
                + " (ch=" + mId + " closed=" + mClosed + " dataSize=" + (data == null ? -1 : data.size()) + ")");
        if (mClosed) {
            // ImsAdapter caches the proxy and may keep writing after the reader
            // saw EOF; fail with a RemoteException instead of a bare IOException.
            Log.e("@M_[" + TAG + "]", "writeEvent id=" + requestId
                    + " DROPPED: ch=" + mId + " already closed");
            throw new RemoteException("volte_imsm ch=" + mId + " closed");
        }
        try {
            synchronized (mWriteLock) {
                writeIntLE(requestId);
                writeIntLE(length);
                for (int i = 0; i < length; i++) {
                    mOut.write(data.get(i) & 0xFF);
                }
                mOut.flush();
            }
            Log.d("@M_[" + TAG + "]", "writeEvent id=" + requestId + " len=" + length
                    + " SENT (ch=" + mId + ")");
        } catch (IOException e) {
            Log.e("@M_[" + TAG + "]", "writeEvent FAILED id=" + requestId + " (ch=" + mId + "): " + e);
            throw new RemoteException("writeEvent failed: " + e);
        }
    }

    /**
     * Not used by the donor. A bare int without framing would corrupt the
     * stream, so this is a logged no-op.
     */
    @Override
    public void writeInt(int value) throws RemoteException {
        Log.w("@M_[" + TAG + "]", "writeInt(" + value + ") ignored — use writeEvent");
    }

    /** HIDL primitive, never called by the donor.  Logged no-op (see writeInt). */
    @Override
    public void writeBytes(ArrayList<Byte> data) throws RemoteException {
        Log.w("@M_[" + TAG + "]", "writeBytes ignored — use writeEvent");
    }

    /**
     * Records the recipient and fires serviceDied(cookie) when the socket
     * reaches EOF (mtkmal gone), so the donor's death recipient reconnects.
     */
    @Override
    public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException {
        mDeathRecipient = recipient;
        mDeathCookie = cookie;
        return true;
    }

    @Override
    public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException {
        if (mDeathRecipient == recipient) {
            mDeathRecipient = null;
            return true;
        }
        return false;
    }

    @Override
    public IHwBinder asBinder() {
        // No HIDL binder backs this channel; the donor never calls asBinder().
        return null;
    }

    // --------------------------------------------------------------- internals

    private void readLoop() {
        try {
            while (!mClosed) {
                int requestId = readIntLE();   // throws EOFException at close
                int length = readIntLE();
                if (length < 0 || length > MAX_FRAME) {
                    Log.e("@M_[" + TAG + "]", "bad frame length " + length + " — closing");
                    break;
                }
                byte[] buf = new byte[length];
                mIn.readFully(buf);
                ArrayList<Byte> list = new ArrayList<>(length);
                for (int i = 0; i < length; i++) {
                    list.add(buf[i]);
                }
                // Log every inbound Va event id, e.g. 900008 = PDN_ACT_REQ (the
                // native stack asking for the IMS PDN, which DataDispatcher turns
                // into requestNetwork(NET_CAPABILITY_IMS)).
                Log.d("@M_[" + TAG + "]", "ch=" + mId + " recv frame id=" + requestId
                        + " len=" + length);
                IImsaIndication ind = mIndication;
                if (ind != null) {
                    try {
                        ind.readEvent(list, requestId, length);
                    } catch (RemoteException e) {
                        Log.e("@M_[" + TAG + "]", "readEvent dispatch: " + e);
                    }
                } else {
                    Log.w("@M_[" + TAG + "]", "ch=" + mId + " frame id=" + requestId
                            + " dropped — no indication set yet");
                }
            }
        } catch (EOFException eof) {
            Log.d("@M_[" + TAG + "]", "ch=" + mId + " volte_imsm EOF — peer closed");
        } catch (IOException e) {
            if (!mClosed) {
                Log.e("@M_[" + TAG + "]", "ch=" + mId + " reader IO: " + e);
            }
        } finally {
            notifyDeath();
        }
    }

    private void notifyDeath() {
        IHwBinder.DeathRecipient r = mDeathRecipient;
        if (r != null) {
            Log.d("@M_[" + TAG + "]", "ch=" + mId + " notifying serviceDied cookie=" + mDeathCookie);
            r.serviceDied(mDeathCookie);
        }
        close();
    }

    private void close() {
        mClosed = true;
        try { mSocket.close(); } catch (IOException ignored) { }
    }

    private void writeIntLE(int v) throws IOException {
        mOut.write(v & 0xFF);
        mOut.write((v >> 8) & 0xFF);
        mOut.write((v >> 16) & 0xFF);
        mOut.write((v >> 24) & 0xFF);
    }

    private int readIntLE() throws IOException {
        int b0 = mIn.read();
        if (b0 < 0) throw new EOFException();
        int b1 = mIn.readUnsignedByte();
        int b2 = mIn.readUnsignedByte();
        int b3 = mIn.readUnsignedByte();
        return (b0 & 0xFF) | ((b1 & 0xFF) << 8) | ((b2 & 0xFF) << 16) | ((b3 & 0xFF) << 24);
    }
}
