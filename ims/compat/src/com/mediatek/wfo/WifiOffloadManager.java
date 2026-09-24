// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek Wi-Fi offload (wfo-common) type, reconstructed from a prebuilt
 * build of the donor source. Wi-Fi calling is not supported; these types only
 * satisfy the compiler. ServiceManager.getService("wfo") returns null, which
 * the donor handles.
 */
package com.mediatek.wfo;

public class WifiOffloadManager {
    public static final String WFO_SERVICE = "wfo";

    public static final String ACTION_NOTIFY_CONNECTION_ERROR =
            "android.intent.action.NOTIFY_CONNECTION_ERROR";
    public static final String ACTION_ROVE_OUT_ALERT = "android.intent.action.ROVE_OUT_ALERT";
    public static final String EXTRA_ERROR_CODE = "error_code";

    public static final int RAN_TYPE_DENY = -1;
    public static final int RAN_TYPE_NONE = -2;
    public static final int RAN_TYPE_UNSPEC = 0;
    public static final int RAN_TYPE_MOBILE_3GPP = 1;
    public static final int RAN_TYPE_WIFI = 2;
    public static final int RAN_TYPE_MOBILE_3GPP2 = 3;

    public static final int HANDOVER_START = 0;
    public static final int HANDOVER_END = 1;
    public static final int HANDOVER_FAILED = -1;

    public static final int CALL_STATE_END = 0;
    public static final int CALL_STATE_ACTIVE = 1;
    public static final int CALL_STATE_ESTABLISHING = 2;

    public static final int CALL_TYPE_VOICE = 1;
    public static final int CALL_TYPE_VIDEO = 2;

    public abstract static class Listener extends IWifiOffloadListener.Stub {
        @Override
        public void onHandover(int simIdx, int stage, int ratType) {
        }

        @Override
        public void onRoveOut(int simIdx, boolean roveOut, int ratType) {
        }

        @Override
        public void onRequestImsSwitch(int simIdx, boolean toWifi) {
        }

        @Override
        public void onWifiPdnOOSStateChanged(int simIdx, int state) {
        }
    }
}
