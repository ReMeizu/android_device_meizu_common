// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek call forwarding data holder. The field set follows a prebuilt
 * build of the donor source; it is only produced and consumed inside this
 * package. toString() is ours.
 */
package com.mediatek.internal.telephony;

public class MtkCallForwardInfo {
    public int status;
    public int reason;
    public int serviceClass;
    public int toa;
    public String number;
    public int timeSeconds;
    public long[] timeSlot;

    public MtkCallForwardInfo() {
    }

    @Override
    public String toString() {
        return super.toString() + " status: " + status
                + " reason: " + reason
                + " serviceClass: " + serviceClass
                + " toa: " + toa
                + " timeSeconds: " + timeSeconds
                + " timeSlot: " + java.util.Arrays.toString(timeSlot);
    }
}
