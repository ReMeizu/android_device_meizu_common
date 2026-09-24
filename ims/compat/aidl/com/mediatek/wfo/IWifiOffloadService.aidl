// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek Wi-Fi offload (wfo-common) type, reconstructed from a prebuilt
 * build of the donor source. Wi-Fi calling is not supported; these types only
 * satisfy the compiler. ServiceManager.getService("wfo") returns null, which
 * the donor handles.
 */
package com.mediatek.wfo;

import com.mediatek.wfo.IWifiOffloadListener;
import com.mediatek.wfo.DisconnectCause;

interface IWifiOffloadService {
    void registerForHandoverEvent(IWifiOffloadListener listener);
    void unregisterForHandoverEvent(IWifiOffloadListener listener);
    void updateCallState(int simIdx, int callId, int callType, int callState);
    void updateRadioState(int simIdx, int state);
    int getRatType(int simIdx);
    boolean isWifiConnected();
    void setEpdgFqdn(int simIdx, String fqdn, boolean isStatic);
    boolean setMccMncAllowList(in String[] list);
    String[] getMccMncAllowList(int simIdx);
    DisconnectCause getDisconnectCause(int simIdx);
    void factoryReset();
}
