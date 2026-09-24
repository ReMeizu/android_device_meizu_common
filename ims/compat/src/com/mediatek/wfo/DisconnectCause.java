// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek Wi-Fi offload (wfo-common) type, reconstructed from a prebuilt
 * build of the donor source. Wi-Fi calling is not supported; these types only
 * satisfy the compiler. ServiceManager.getService("wfo") returns null, which
 * the donor handles.
 */
package com.mediatek.wfo;

import android.os.Parcel;
import android.os.Parcelable;

public class DisconnectCause implements Parcelable {
    public int errorCause;
    public int subErrorCause;

    public DisconnectCause(int errorCause, int subErrorCause) {
        this.errorCause = errorCause;
        this.subErrorCause = subErrorCause;
    }

    public int getErrorCause() {
        return errorCause;
    }

    public int getSubErrorCause() {
        return subErrorCause;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(errorCause);
        out.writeInt(subErrorCause);
    }

    @Override
    public String toString() {
        return "DisconnectCause{errorCause=" + errorCause
                + ", subErrorCause=" + subErrorCause + "}";
    }

    public static final Parcelable.Creator<DisconnectCause> CREATOR =
            new Parcelable.Creator<DisconnectCause>() {
        @Override
        public DisconnectCause createFromParcel(Parcel in) {
            return new DisconnectCause(in.readInt(), in.readInt());
        }

        @Override
        public DisconnectCause[] newArray(int size) {
            return new DisconnectCause[size];
        }
    };
}
