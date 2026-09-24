// SPDX-License-Identifier: Apache-2.0

/*
 * Stand-in for the MediaTek HIDL type. Field names and types follow the
 * MediaTek hidl-gen output; legacy vendors publish no HIDL radio service.
 */
package vendor.mediatek.hardware.radio.V3_0;

/**
 * Dialog event package entry (IMS external call state). Plain data holder;
 * the donor only reads its fields, so HIDL parcel marshalling is omitted.
 */
public final class Dialog {
    public int dialogId = 0;
    public String address = new String();
    public boolean isPullable = false;
    public int callState = 0;
    public int callType = 0;
    public boolean isCallHeld = false;

    @Override
    public String toString() {
        return "{.dialogId = " + dialogId + ", .address = " + address
                + ", .isPullable = " + isPullable + ", .callState = " + callState
                + ", .callType = " + callType + ", .isCallHeld = " + isCallHeld + "}";
    }
}
