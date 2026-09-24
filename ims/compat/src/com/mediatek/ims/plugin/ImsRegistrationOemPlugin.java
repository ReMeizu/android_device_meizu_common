// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek framework type used by the donor source, reconstructed from a
 * prebuilt build of the donor (signatures and constant values). The MediaTek
 * telephony framework libraries are not available.
 */
package com.mediatek.ims.plugin;

public interface ImsRegistrationOemPlugin {
    void broadcastImsRegistration(int phoneId, int regState, boolean isRegistered);
}
