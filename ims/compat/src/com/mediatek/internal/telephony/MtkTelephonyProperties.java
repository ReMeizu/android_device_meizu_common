// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.internal.telephony;

public interface MtkTelephonyProperties {
    String CFU_QUERY_ICCID_PROP = "persist.vendor.radio.cfu.iccid.";
    String CFU_QUERY_OVER_IMS = "persist.vendor.radio.cfu_over_ims";
    String CFU_QUERY_SIM_CHANGED_PROP = "persist.vendor.radio.cfu.change.";
    String CFU_QUERY_TYPE_DEF_VALUE = "0";
    String CFU_QUERY_TYPE_PROP = "persist.vendor.radio.cfu.querytype";
    String CFU_STATUS_SYNC_FOR_OTA = "persist.vendor.radio.cfu.sync_for_ota";
    String PROPERTY_ACTIVE_MD = "vendor.ril.active.md";
    String PROPERTY_ERROR_MESSAGE_FROM_XCAP = "vendor.gsm.radio.ss.errormsg";
    String PROPERTY_EXTERNAL_DISABLE_SIM_DIALOG = "vendor.gsm.disable.sim.dialog";
    String PROPERTY_EXTERNAL_SIM_ENABLED = "vendor.gsm.external.sim.enabled";
    String PROPERTY_EXTERNAL_SIM_INSERTED = "vendor.gsm.external.sim.inserted";
    String PROPERTY_EXTERNAL_SIM_TIMEOUT = "vendor.gsm.external.sim.timeout";
    String PROPERTY_ICC_OPERATOR_DEFAULT_NAME = "vendor.gsm.sim.operator.default-name";
    String PROPERTY_INECM_MODE_BY_SLOT = "vendor.ril.cdma.inecmmode_by_slot";
    String PROPERTY_NITZ_OPER_CODE = "persist.vendor.radio.nitz_oper_code";
    String PROPERTY_NITZ_OPER_LNAME = "persist.vendor.radio.nitz_oper_lname";
    String PROPERTY_NITZ_OPER_SNAME = "persist.vendor.radio.nitz_oper_sname";
    String PROPERTY_PERSIST_EXTERNAL_SIM = "persist.vendor.radio.external.sim";
    String PROPERTY_PERSIST_EXTERNAL_SIM_TIMEOUT = "persist.vendor.radio.vsim.timeout";
    String PROPERTY_PREFERED_AKA_SIM = "vendor.gsm.prefered.aka.sim.slot";
    String PROPERTY_PREFERED_REMOTE_SIM = "vendor.gsm.prefered.rsim.slot";
    String PROPERTY_TBCW_MODE = "persist.vendor.radio.terminal-based.cw";
    String PROPERTY_UT_CFU_NOTIFICATION_MODE = "persist.vendor.radio.cfu.mode";
    String SS_SERVICE_CLASS_PROP = "vendor.gsm.radio.ss.sc";
    String TBCW_DISABLED = "disabled_tbcw";
    String TBCW_OFF = "enabled_tbcw_off";
    String TBCW_OFF_VOLTE_ONLY = "tbcw_off_volte_only";
    String TBCW_ON = "enabled_tbcw_on";
    String TBCW_ON_VOLTE_ONLY = "tbcw_on_volte_only";
    String UT_CFU_NOTIFICATION_MODE_DISABLED = "disabled_cfu_mode";
    String UT_CFU_NOTIFICATION_MODE_OFF = "enabled_cfu_mode_off";
    String UT_CFU_NOTIFICATION_MODE_ON = "enabled_cfu_mode_on";
}
