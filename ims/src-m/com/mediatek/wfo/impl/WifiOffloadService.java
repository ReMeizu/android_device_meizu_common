// SPDX-License-Identifier: Apache-2.0

package com.mediatek.wfo.impl;

import android.content.Context;
import android.telephony.TelephonyManager;
import android.util.Log;


/**
 * Marshmallow variant of src/com/mediatek/wfo/impl/WifiOffloadService.java,
 * built when IMS_VENDOR_GEN := m. Same job: tell MAL's ePDG entity the SIM
 * identity, without which RDS keeps the IMS control path closed on LTE.
 *
 * libwfo_jni registers against exactly this class name and aborts on any
 * missing native, and the M table differs from the N one (nativeInit()I
 * instead of nativeInit()V), so it needs its own class. The natives below are
 * the M libwfo_jni table. There is no nativeConnectToMal: nativeInit sets up
 * the RDS connection and returns 1 on success, 0 otherwise.
 *
 * Callbacks differ from N: onPdnStateChanged(Z), onPdnRanTypeChanged(II),
 * onDisconnectCauseNotify(II), and there is no onRssiMonitorRequest.
 */
public class WifiOffloadService {
    private static final String TAG = "ImsWfo";

    private static boolean sLoaded;
    private static boolean sConnected;

    private native int  nativeInit();
    private native void nativeClose();
    private native int  nativeGetRatType();
    private native com.mediatek.wfo.DisconnectCause nativeGetDisconnectCause();
    private native void nativeSetWosProfile(boolean a, boolean b, boolean c, String s,
            boolean d, int e, int f, boolean g);
    private native void nativeSetWifiStatus(boolean up, String a, String b, String c, String d);
    private native void nativeSetCallState(int a, int b, int c);
    private native void nativeSetServiceState(int simIdx, int a, boolean b, int c, int d, String s);
    private native void nativeSetSimInfo(int simIdx, String imei, String imsi,
            String mccMnc, String impi, int simType, boolean simReady, boolean isMainSim);
    private native void nativeSetRadioState(int a, int b, int c);

    private void onHandover(int a, int b)                 { Log.d(TAG, "onHandover " + a + " " + b); }
    private void onRoveOut(boolean a, int b)              { Log.d(TAG, "onRoveOut " + a + " " + b); }
    private void onPdnStateChanged(boolean a)             { Log.d(TAG, "onPdnStateChanged " + a); }
    private void onPdnRanTypeChanged(int a, int b)        { Log.d(TAG, "onPdnRanTypeChanged " + a + " " + b); }
    private void onMalReset()                             { Log.d(TAG, "onMalReset"); sConnected = false; }
    private void onDisconnectCauseNotify(int a, int b)    { Log.d(TAG, "onDisconnectCauseNotify " + a + " " + b); }
    private void onRequestSetWifiDisabled(int a)          { Log.d(TAG, "onRequestSetWifiDisabled " + a); }
    private void onRequestImsSwitch(int a, boolean b)     { Log.d(TAG, "onRequestImsSwitch " + a + " " + b); }

    private static synchronized boolean load() {
        if (sLoaded) return true;
        try {
            System.loadLibrary("wfo_jni");
            sLoaded = true;
        } catch (Throwable t) {
            Log.e(TAG, "libwfo_jni not loadable: " + t);
        }
        return sLoaded;
    }

    // One worker, one pending job, off the caller's thread; see the N variant.
    private static final java.util.concurrent.ExecutorService sWorker =
            java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                @Override public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ImsWfo-sim"); t.setDaemon(true); return t;
                }
            });
    private static volatile boolean sQueued;

    /** Tells MAL's ePDG entity about the main SIM. Safe to call more than once. */
    public static void notifyMainSim(final Context ctx, final int phoneId) {
        if (sQueued) return;
        sQueued = true;
        sWorker.execute(new Runnable() {
            @Override public void run() {
                try { notifyMainSimBlocking(ctx, phoneId); } finally { sQueued = false; }
            }
        });
    }

    private static synchronized void notifyMainSimBlocking(Context ctx, int phoneId) {
        if (!load()) return;
        WifiOffloadService self = new WifiOffloadService();

        TelephonyManager tm = TelephonyManager.from(ctx);
        int subId = android.telephony.SubscriptionManager.INVALID_SUBSCRIPTION_ID;
        try {
            int[] subs = android.telephony.SubscriptionManager.getSubId(phoneId);
            if (subs != null && subs.length > 0) subId = subs[0];
        } catch (Throwable ignored) { }
        if (subId == android.telephony.SubscriptionManager.INVALID_SUBSCRIPTION_ID) {
            Log.w(TAG, "no subId for phone " + phoneId);
            return;
        }

        String imsi   = safe(tm.getSubscriberId(subId));
        String imei   = safe(tm.getImei(phoneId));
        String mccMnc = safe(tm.getSimOperator(subId));
        String impi = "";
        try {
            String v = tm.getIsimImpi();
            if (v != null) impi = v;
        } catch (Throwable ignored) { }
        int simType = 1;   // USIM, as in the N twin
        boolean simReady = tm.getSimState(phoneId) == TelephonyManager.SIM_STATE_READY;

        try {
            if (!sConnected) {
                // 1 when the RDS connection was set up, 0 otherwise.
                int rc = self.nativeInit();
                sConnected = rc == 1;
                Log.d(TAG, "connect to MAL (M) rc=" + rc);
                if (!sConnected) return;
            }
            self.nativeSetSimInfo(phoneId, imei, imsi, mccMnc, impi, simType, simReady, true);
            Log.d(TAG, "notifyMalSimInfo simIdx=" + phoneId + " simReady=" + simReady
                    + " simType=" + simType + " mccMnc=" + mccMnc
                    + " imsiLen=" + imsi.length() + " impiLen=" + impi.length());
        } catch (Throwable t) {
            Log.e(TAG, "native sim info failed: " + t);
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
