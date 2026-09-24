// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.ims.plugin;

import android.content.Context;

public interface ImsManagerOemPlugin {
    boolean hasPlugin();
    void updateImsServiceConfig(Context context, int phoneId, boolean force);
}
