// SPDX-License-Identifier: Apache-2.0

/*
 * Stub of the MediaTek RadioCapabilitySwitchUtil. The donor only uses
 * getMainCapabilityPhoneId() and isDssNoResetSupport().
 *
 * The original reads persist.vendor.radio.simswitch and per-slot SIM
 * properties that legacy vendors do not publish. This stub reports slot 0 as
 * the main capability slot and no DSS-no-reset support.
 */
package com.mediatek.internal.telephony;

public class RadioCapabilitySwitchUtil {
    private static final String LOG_TAG = "RadioCapabilitySwitchUtil";

    /** Property name kept from the original class. */
    public static final String PROPERTY_CAPABILITY_SWITCH = "persist.vendor.radio.simswitch";

    /** Stub: always slot 0. */
    public static int getMainCapabilityPhoneId() {
        android.telephony.Rlog.d(LOG_TAG, "Stub: getMainCapabilityPhoneId() -> 0");
        return 0;
    }

    /** Stub: DSS-no-reset is not supported. */
    public static boolean isDssNoResetSupport() {
        return false;
    }
}
