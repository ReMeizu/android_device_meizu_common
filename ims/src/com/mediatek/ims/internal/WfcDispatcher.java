// SPDX-License-Identifier: Apache-2.0

/*
 * Stub of the donor's WfcDispatcher (Wi-Fi calling). The donor class needs
 * TelephonyIntents.ACTION_LOCATED_PLMN_CHANGED and EXTRA_ISO, which are
 * MediaTek additions to the framework. Wi-Fi calling is not supported; this
 * keeps the surface ImsEventDispatcher uses and does nothing.
 */
package com.mediatek.ims.internal;

import android.content.Context;
import android.util.Log;

import com.mediatek.ims.ImsAdapter.VaEvent;
import com.mediatek.ims.ImsAdapter.VaSocketIO;
import com.mediatek.ims.ImsEventDispatcher;

public class WfcDispatcher implements ImsEventDispatcher.VaEventDispatcher {
    private static final String TAG = "ImsWfcDispatcher";

    public WfcDispatcher(Context context, VaSocketIO io) {
        log("Stub: WfcDispatcher — Wi-Fi Calling is out of scope for this port");
    }

    public void enableRequest(int phoneId) {
        log("Stub: enableRequest(" + phoneId + ") ignored");
    }

    public void disableRequest(int phoneId) {
        log("Stub: disableRequest(" + phoneId + ") ignored");
    }

    @Override
    public void vaEventCallback(VaEvent event) {
        // Stub: WFC Va events are never produced.
    }

    protected void log(String s) {
        Log.d(TAG, s);
    }
}
