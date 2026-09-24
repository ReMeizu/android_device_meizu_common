// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.ims;

import android.os.Parcel;
import android.os.Parcelable;

public class MtkImsCallForwardInfo implements Parcelable {
    public int mCondition;
    public int mStatus;
    public int mToA;
    public int mServiceClass;
    public String mNumber;
    public int mTimeSeconds;
    public long[] mTimeSlot;

    public MtkImsCallForwardInfo() {
    }

    public MtkImsCallForwardInfo(Parcel in) {
        readFromParcel(in);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(mCondition);
        out.writeInt(mStatus);
        out.writeInt(mToA);
        out.writeInt(mServiceClass);
        out.writeString(mNumber);
        out.writeInt(mTimeSeconds);
        out.writeLongArray(mTimeSlot == null ? new long[0] : mTimeSlot);
    }

    private void readFromParcel(Parcel in) {
        mCondition = in.readInt();
        mStatus = in.readInt();
        mToA = in.readInt();
        mServiceClass = in.readInt();
        mNumber = in.readString();
        mTimeSeconds = in.readInt();
        mTimeSlot = in.createLongArray();
    }

    @Override
    public String toString() {
        return super.toString() + " mCondition: " + mCondition
                + " mStatus: " + mStatus
                + " mToA: " + mToA
                + " mServiceClass: " + mServiceClass
                + " mTimeSeconds: " + mTimeSeconds
                + " mTimeSlot: " + java.util.Arrays.toString(mTimeSlot);
    }

    public static final Parcelable.Creator<MtkImsCallForwardInfo> CREATOR =
            new Parcelable.Creator<MtkImsCallForwardInfo>() {
        @Override
        public MtkImsCallForwardInfo createFromParcel(Parcel in) {
            return new MtkImsCallForwardInfo(in);
        }

        @Override
        public MtkImsCallForwardInfo[] newArray(int size) {
            return new MtkImsCallForwardInfo[size];
        }
    };
}
