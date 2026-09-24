// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.gba;

import android.os.Parcel;
import android.os.Parcelable;

public class NafSessionKey implements Parcelable {
    private String mBtid;
    private byte[] mKey;
    private String mKeylifetime;
    private String mNafKeyName;
    private String mAuthHeader;
    private byte[] mNafId;
    private Exception mException;

    public NafSessionKey() {
    }

    public NafSessionKey(String btid, byte[] key, String keylifetime) {
        mBtid = btid;
        mKey = key;
        mKeylifetime = keylifetime;
    }

    public String getBtid() { return mBtid; }
    public void setBtid(String btid) { mBtid = btid; }
    public byte[] getKey() { return mKey; }
    public void setKey(byte[] key) { mKey = key; }
    public String getKeylifetime() { return mKeylifetime; }
    public void setKeylifetime(String keylifetime) { mKeylifetime = keylifetime; }
    public String getNafKeyName() { return mNafKeyName; }
    public void setNafKeyName(String nafKeyName) { mNafKeyName = nafKeyName; }
    public String getAuthHeader() { return mAuthHeader; }
    public void setAuthHeader(String authHeader) { mAuthHeader = authHeader; }
    public byte[] getNafId() { return mNafId; }
    public void setNafId(byte[] nafId) { mNafId = nafId; }
    public Exception getException() { return mException; }
    public void setException(Exception e) { mException = e; }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeString(mBtid);
        out.writeByteArray(mKey);
        out.writeString(mKeylifetime);
        out.writeString(mNafKeyName);
        out.writeString(mAuthHeader);
        out.writeByteArray(mNafId);
    }

    private void readFromParcel(Parcel in) {
        mBtid = in.readString();
        mKey = in.createByteArray();
        mKeylifetime = in.readString();
        mNafKeyName = in.readString();
        mAuthHeader = in.readString();
        mNafId = in.createByteArray();
    }

    public static final Parcelable.Creator<NafSessionKey> CREATOR =
            new Parcelable.Creator<NafSessionKey>() {
        @Override
        public NafSessionKey createFromParcel(Parcel in) {
            NafSessionKey k = new NafSessionKey();
            k.readFromParcel(in);
            return k;
        }

        @Override
        public NafSessionKey[] newArray(int size) {
            return new NafSessionKey[size];
        }
    };
}
