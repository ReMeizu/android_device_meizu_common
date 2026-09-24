// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IMS internal AIDL, reconstructed from the method signatures of a
 * prebuilt build of the donor source. Argument names are ours.
 *
 * Transaction codes may differ from MediaTek's. This only matters if a client
 * outside this APK binds to the interface, and none does.
 */
package com.mediatek.ims.internal;

import android.telephony.ims.ImsCallProfile;
import android.telephony.ims.aidl.IImsCallSessionListener;
import android.telephony.ims.aidl.IImsSmsListener;
import com.android.ims.internal.IImsCallSession;
import com.android.ims.internal.IImsRegistrationListener;
import com.android.ims.internal.IImsUt;
import com.mediatek.gba.NafSessionKey;
import com.mediatek.ims.internal.IMtkImsCallSession;
import com.mediatek.ims.internal.IMtkImsConfig;
import com.mediatek.ims.internal.IMtkImsUt;

interface IMtkImsService {
    int getImsState(int phoneId);
    void UpdateImsState(int phoneId);
    void deregisterIms(int phoneId);
    int[] getImsNetworkState(int phoneId);
    int getImsRegUriType(int phoneId);
    int getModemMultiImsCount();
    int getCurrentCallCount(int phoneId);
    void hangupAllCall(int phoneId);
    boolean isCameraAvailable();
    void updateRadioState(int radioState, int phoneId);
    void registerProprietaryImsListener(int phoneId, in IImsRegistrationListener listener);
    void addImsSmsListener(int phoneId, in IImsSmsListener listener);
    void sendSms(int phoneId, int token, int messageRef, String format, String smsc,
            boolean isRetry, in byte[] pdu);
    // Seven arguments, as declared by the donor's MtkImsService.
    void setCallIndication(int phoneId, String callId, String callNum, int seqNum,
            String toNumber, boolean isAllow, int cause);
    IMtkImsCallSession createMtkCallSession(int phoneId, in ImsCallProfile profile,
            in IImsCallSessionListener listener, in IImsCallSession session);
    IMtkImsCallSession getPendingMtkCallSession(String callId);
    IMtkImsConfig getConfigInterfaceEx(int phoneId);
    IMtkImsUt getMtkUtInterface(int phoneId);
    IImsUt getUtInterface(int phoneId);
    NafSessionKey runGbaAuthentication(String nafFqdn, in byte[] nafSecureProtocolId,
            boolean forceRun, int netId, int phoneId);
}
