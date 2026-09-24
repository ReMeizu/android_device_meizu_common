// SPDX-License-Identifier: Apache-2.0

package com.mediatek.wfo.impl;

import android.content.Context;
import android.telephony.TelephonyManager;
import android.util.Log;


/**
 * The part of MediaTek's WifiOffloadService that the LTE path needs.
 *
 * The ePDG entity inside mtkmal only reports itself ready after it has been
 * told the SIM identity, which libwfo_jni's nativeSetSimInfo does. Until then
 * the MAL data manager does not pass the IMS bearer notification down and
 * IMCB never starts registration, even on LTE without Wi-Fi calling. The full
 * WfoService depends on MediaTek framework classes and cannot be used.
 *
 * libwfo_jni registers its natives against exactly this class name. The
 * nativeSetSimInfo argument order matches the stock service; simType is the
 * card application type. Call order is nativeConnectToMal, nativeInit, then
 * the setters, as in stock.
 */
public class WifiOffloadService {
    private static final String TAG = "ImsWfo";

    private static boolean sLoaded;
    private static boolean sConnected;

    /*
     * Every native libwfo_jni registers must exist with the exact signature,
     * or JNI_OnLoad aborts the process. Only four are called; the rest are
     * declared so registration succeeds.
     */
    private native int  nativeConnectToMal();
    private native void nativeInit();
    private native void nativeClose();
    private native int  nativeGetRatType();
    private native com.mediatek.wfo.DisconnectCause nativeGetDisconnectCause();
    private native void nativeSetCallState(int a, int b, int c, int d);
    private native void nativeSetRadioState(int a, int b, int c);
    private native void nativeSetServiceState(int simIdx, int a, boolean b, int c, int d, String s);
    private native void nativeSetSimInfo(int simIdx, String imei, String imsi,
            String mccMnc, String impi, int simType, boolean simReady, boolean isMainSim);
    private native void nativeSetWfcSupported(int simIdx, int supported);
    private native void nativeSetWifiQuality(int a, int b);
    private native void nativeSetWifiStatus(boolean up, String a, String b, String c, String d);
    private native void nativeSetWosProfile(int a, boolean b, boolean c, boolean d, String s,
            boolean e, int f, int g, boolean h);

    /*
     * Callbacks the native side invokes through GetMethodID. They must exist
     * with these exact signatures or the process dies with NoSuchMethodError.
     * The LTE path only needs the entity to be ready, so they just log.
     */
    private void onHandover(int a, int b)                     { Log.d(TAG, "onHandover " + a + " " + b); }
    private void onPdnRanTypeChanged(int a, int b, int c)     { Log.d(TAG, "onPdnRanTypeChanged " + a + " " + b + " " + c); }
    private void onMalReset()                                 { Log.d(TAG, "onMalReset"); sConnected = false; }
    private void onDisconnectCauseNotify(int a, int b, int c) { Log.d(TAG, "onDisconnectCauseNotify " + a + " " + b + " " + c); }
    private void onPdnStateChanged(int a, boolean b)          { Log.d(TAG, "onPdnStateChanged " + a + " " + b); }
    private void onRequestImsSwitch(int a, boolean b)         { Log.d(TAG, "onRequestImsSwitch " + a + " " + b); }
    private void onRequestSetWifiDisabled(int a)              { Log.d(TAG, "onRequestSetWifiDisabled " + a); }
    private void onRoveOut(boolean a, int b)                  { Log.d(TAG, "onRoveOut " + a + " " + b); }
    private void onRssiMonitorRequest(int a, int b, int[] c)  { Log.d(TAG, "onRssiMonitorRequest " + a + " " + b); }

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

    /**
     * Tells MAL's ePDG entity about the main SIM. Safe to call more than once.
     *
     * Runs on a worker thread: nativeConnectToMal blocks until MAL answers,
     * which on the main thread causes an ANR, and killing the process also
     * drops its rild-ims connection.
     */
    private static final java.util.concurrent.ExecutorService sWorker =
            java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory() {
                @Override public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "ImsWfo-sim"); t.setDaemon(true); return t;
                }
            });
    private static volatile boolean sQueued;

    public static void notifyMainSim(final Context ctx, final int phoneId) {
        // One worker, one pending job: enableImsAdapter runs on every IMS state
        // change. If a job is already queued it reads the current SIM state.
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

        // PhoneFactory is only populated in the phone process; use the public
        // managers by subId instead.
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
        // IMPI comes from the ISIM. When unreadable, pass an empty string like
        // the stock service; the native side derives it from the IMSI.
        String impi = "";
        try {
            String v = tm.getIsimImpi();
            if (v != null) impi = v;
        } catch (Throwable ignored) { }

        // Stock maps the application type "USIM" -> 1, "SIM" -> 0. A card with
        // an ISIM is a USIM.
        int simType = 1;

        boolean simReady = tm.getSimState(phoneId) == TelephonyManager.SIM_STATE_READY;

        try {
            if (!sConnected) {
                int rc = self.nativeConnectToMal();
                self.nativeInit();
                sConnected = true;
                Log.d(TAG, "connected to MAL rc=" + rc);
            }
            self.nativeSetSimInfo(phoneId, imei, imsi, mccMnc, impi, simType, simReady, true);
            self.nativeSetWfcSupported(phoneId, 0);
            Log.d(TAG, "notifyMalSimInfo simIdx=" + phoneId + " simReady=" + simReady
                    + " simType=" + simType + " mccMnc=" + mccMnc
                    + " imsiLen=" + imsi.length() + " impiLen=" + impi.length());
        } catch (Throwable t) {
            Log.e(TAG, "native sim info failed: " + t);
        }
    }

    private static String safe(String s) { return s == null ? "" : s; }
}
