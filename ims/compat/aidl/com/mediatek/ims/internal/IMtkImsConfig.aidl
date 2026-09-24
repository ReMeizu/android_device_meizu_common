// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IMS internal AIDL, reconstructed from the method signatures of a
 * prebuilt build of the donor source. Argument names are ours.
 *
 * Transaction codes may differ from MediaTek's. This only matters if a client
 * outside this APK binds to the interface, and none does.
 */
package com.mediatek.ims.internal;

import com.android.ims.ImsConfigListener;

interface IMtkImsConfig {
    int getProvisionedValue(int item);
    int setProvisionedValue(int item, int value);
    String getProvisionedStringValue(int item);
    int setProvisionedStringValue(int item, String value);
    void getFeatureValue(int feature, int network, in ImsConfigListener listener);
    void setFeatureValue(int feature, int network, int value, in ImsConfigListener listener);
    void setMultiFeatureValues(in int[] features, in int[] networks, in int[] values,
            in ImsConfigListener listener);
    void getVideoQuality(in ImsConfigListener listener);
    void setVideoQuality(int quality, in ImsConfigListener listener);
    int getImsResCapability(int type);
    void setImsResCapability(int type, int value);
    int[] setModemImsCfg(in String[] keys, in String[] values, int phoneId);
    int[] setModemImsWoCfg(in String[] keys, in String[] values, int phoneId);
    int[] setModemImsIwlanCfg(in String[] keys, in String[] values, int phoneId);
    void setVoltePreference(int preference);
    void setWfcMode(int mode);
}
