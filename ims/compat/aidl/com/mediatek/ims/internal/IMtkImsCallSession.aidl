// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IMS internal AIDL, reconstructed from the method signatures of a
 * prebuilt build of the donor source. Argument names are ours.
 *
 * Transaction codes may differ from MediaTek's. This only matters if a client
 * outside this APK binds to the interface, and none does.
 */
package com.mediatek.ims.internal;

import android.os.Message;
import android.os.Messenger;
import android.telephony.ims.ImsCallProfile;
import android.telephony.ims.ImsReasonInfo;
import com.android.ims.internal.IImsCallSession;
import com.mediatek.ims.internal.IMtkImsCallSessionListener;

interface IMtkImsCallSession {
    void close();
    String getCallId();
    ImsCallProfile getCallProfile();
    void setListener(in IMtkImsCallSessionListener listener);
    IImsCallSession getIImsCallSession();
    void setIImsCallSession(in IImsCallSession session);
    boolean isIncomingCallMultiparty();
    void resume();
    void explicitCallTransfer();
    void unattendedCallTransfer(String number, int type);
    void deviceSwitch(String targetDevice, String sourceDevice);
    void cancelDeviceSwitch();
    void notifyDeviceSwitched();
    void notifyDeviceSwitchFailed(in ImsReasonInfo reasonInfo);
    void callTerminated();
    void notifyRttECCRedialEvent();
    // Overridden by the donor's MtkImsCallSessionProxy.
    void notifyRttSpeechEvent(int speech);
    void notifyTextCapabilityChanged(int localRtt, int peerRtt, int localCc, int peerCc);
    void sendDtmfbyTarget(char c, in Message result, in Messenger messenger);
}
