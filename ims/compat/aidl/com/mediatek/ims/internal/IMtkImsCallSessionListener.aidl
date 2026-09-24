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
import android.telephony.ims.ImsReasonInfo;
import com.mediatek.ims.internal.IMtkImsCallSession;

interface IMtkImsCallSessionListener {
    void callSessionMergeStarted(in IMtkImsCallSession session, in IMtkImsCallSession newSession,
            in ImsCallProfile profile);
    void callSessionMergeComplete(in IMtkImsCallSession session);
    void callSessionTransferred(in IMtkImsCallSession session);
    void callSessionTransferFailed(in IMtkImsCallSession session, in ImsReasonInfo reasonInfo);
    void callSessionDeviceSwitched(in IMtkImsCallSession session);
    void callSessionDeviceSwitchFailed(in IMtkImsCallSession session, in ImsReasonInfo reasonInfo);
    void callSessionRedialEcc(in IMtkImsCallSession session);
    void callSessionRttEventReceived(in IMtkImsCallSession session, int event);
    void callSessionTextCapabilityChanged(in IMtkImsCallSession session, int localRtt,
            int peerRtt, int localCc, int peerCc);
}
