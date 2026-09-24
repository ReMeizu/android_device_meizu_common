// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek Wi-Fi offload (wfo-common) type, reconstructed from a prebuilt
 * build of the donor source. Wi-Fi calling is not supported; these types only
 * satisfy the compiler. ServiceManager.getService("wfo") returns null, which
 * the donor handles.
 */
package com.mediatek.wfo;

import com.mediatek.wfo.IWifiOffloadService;

interface IMwiService {
    IWifiOffloadService getWfcHandlerInterface();
}
