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
import com.mediatek.ims.internal.IMtkImsUtListener;

interface IMtkImsUt {
    void setListener(in IMtkImsUtListener listener);
    int queryCallForwardInTimeSlot(int condition);
    int updateCallForwardInTimeSlot(int action, int condition, String number, int serviceClass,
            in long[] timeSlot);
    int updateCallBarringForServiceClass(String facility, int action, int serviceClass,
            in String[] barrList, int passwordType);
    boolean isSupportCFT();
    String getUtIMPUFromNetwork();
    String getXcapConflictErrorMessage();
    void setupXcapUserAgentString(String userAgent);
    void processECT(in Message result, in Messenger messenger);
}
