// SPDX-License-Identifier: Apache-2.0

/*
 * TelephonyManager.setTelephonyProperty(int, String, String), removed in
 * Android 11, ported from the Android 9 implementation. Used by the donor's
 * MtkSuppServExt. The format must stay compatible with
 * TelephonyManager.getTelephonyProperty(): a comma-separated list indexed by
 * phoneId.
 */
package com.mediatek.ims.port;

import android.os.SystemProperties;
import android.telephony.Rlog;
import android.telephony.SubscriptionManager;

public final class TelephonyProperty {
    private static final String TAG = "ImsTelephonyProperty";

    private TelephonyProperty() {
    }

    /** Same semantics as the removed TelephonyManager.setTelephonyProperty(). */
    public static void set(int phoneId, String property, String value) {
        String propVal = "";
        String p[] = null;
        String prop = SystemProperties.get(property);

        if (value == null) {
            value = "";
        }

        if (prop != null) {
            p = prop.split(",");
        }

        if (!SubscriptionManager.isValidPhoneId(phoneId)) {
            Rlog.d(TAG, "set: invalid phoneId=" + phoneId + " property=" + property
                    + " value: " + value + " prop=" + prop);
            return;
        }

        for (int i = 0; i < phoneId; i++) {
            String str = "";
            if ((p != null) && (i < p.length)) {
                str = p[i];
            }
            propVal = propVal + str + ",";
        }

        propVal = propVal + value;
        if (p != null) {
            for (int i = phoneId + 1; i < p.length; i++) {
                propVal = propVal + "," + p[i];
            }
        }

        if (propVal.length() > SystemProperties.PROP_VALUE_MAX) {
            Rlog.d(TAG, "set: property too long phoneId=" + phoneId + " property=" + property
                    + " value: " + value + " propVal=" + propVal);
            return;
        }

        SystemProperties.set(property, propVal);
    }
}
