// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.ims;

public class MtkImsConstants {
    public static final String ACTION_IMS_SERVICE_DEREGISTERED = "com.android.ims.IMS_SERVICE_DEREGISTERED";
    public static final String ACTION_MTK_IMS_SERVICE_UP = "com.mediatek.ims.MTK_IMS_SERVICE_UP";
    public static final int AUDIO_QUALITY_EVS_AWB = 21;
    public static final String EXTRA_DIAL_STRING = "android:imsDialString";
    public static final int MTK_CONFIG_START = 1000;
    public static final String MTK_IMS_SERVICE = "mtkIms";
    public static final String MULTI_IMS_SUPPORT = "persist.vendor.mims_support";
    public static final int OOS_END_WITH_DISCONN = 0;
    public static final int OOS_END_WITH_RESUME = 2;
    public static final int OOS_START = 1;
    public static final String PROPERTY_CAPABILITY_SWITCH = "persist.vendor.radio.simswitch";
    public static final int SERVICE_REG_CAPABILITY_EVENT_ECC_NOT_SUPPORT = 4;
    public static final int SERVICE_REG_CAPABILITY_EVENT_ECC_SUPPORT = 2;
    public static final int SERVICE_REG_EVENT_WIFI_PDN_OOS_END_WITH_DISCONN = 6;
    public static final int SERVICE_REG_EVENT_WIFI_PDN_OOS_END_WITH_RESUME = 7;
    public static final int SERVICE_REG_EVENT_WIFI_PDN_OOS_START = 5;
    public static final String WFC_IMS_ENABLED_SIM2 = "wfc_ims_enabled_sim2";
    public static final String WFC_IMS_ENABLED_SIM3 = "wfc_ims_enabled_sim3";
    public static final String WFC_IMS_ENABLED_SIM4 = "wfc_ims_enabled_sim4";

    // Members used by the donor but missing from the older prebuilt the rest
    // of this file was recovered from.

    /**
     * Carrier config key. Stub: MediaTek's real string is unknown. An unknown
     * key reads as false ("enhanced call blocking not supported").
     */
    public static final String MTK_KEY_SUPPORT_ENHANCED_CALL_BLOCKING_BOOL =
            "mtk_support_enhanced_call_blocking_bool";

    /**
     * Incoming call indication broadcast and its extras. Stub: the strings are
     * not MediaTek's. Nothing on LineageOS listens for this broadcast.
     */
    public static final String ACTION_IMS_INCOMING_CALL_INDICATION =
            "com.mediatek.ims.IMS_INCOMING_CALL_INDICATION";
    public static final String EXTRA_CALL_MODE = "call_mode";
    public static final String EXTRA_SEQ_NUM = "seq_num";
    public static final String EXTRA_PHONE_ID = "phone_id";
    public static final String EXTRA_MT_TO_NUMBER = "mt_to_number";

    /**
     * MediaTek provisioning items on top of AOSP's
     * com.android.ims.ImsConfig.ConfigConstants. The donor's ImsConfigContract
     * indexes sMtkConfigNames { EPDG_ADDRESS, PUBLISH_ERROR_RETRY_TIMER,
     * VOICE_DOMAIN_PREFERENCE } by configId - MTK_CONFIG_START, which fixes
     * these ids to 1000..1002.
     */
    public static class ConfigConstants extends com.android.ims.ImsConfig.ConfigConstants {
        public static final int CONFIG_START = MTK_CONFIG_START;

        public static final int EPDG_ADDRESS = MTK_CONFIG_START;
        public static final int PUBLISH_ERROR_RETRY_TIMER = MTK_CONFIG_START + 1;
        public static final int VOICE_DOMAIN_PREFERENCE = MTK_CONFIG_START + 2;

        public static final int PROVISIONED_CONFIG_START = EPDG_ADDRESS;
        public static final int PROVISIONED_CONFIG_END = VOICE_DOMAIN_PREFERENCE;
    }
}
