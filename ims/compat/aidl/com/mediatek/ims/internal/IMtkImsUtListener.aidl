// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IMS internal AIDL, reconstructed from the method signatures of a
 * prebuilt build of the donor source. Argument names are ours.
 *
 * Transaction codes may differ from MediaTek's. This only matters if a client
 * outside this APK binds to the interface, and none does.
 */
package com.mediatek.ims.internal;

import com.mediatek.ims.MtkImsCallForwardInfo;
import com.mediatek.ims.internal.IMtkImsUt;

interface IMtkImsUtListener {
    void utConfigurationCallForwardInTimeSlotQueried(in IMtkImsUt ut, int id,
            in MtkImsCallForwardInfo[] cfInfo);
}
