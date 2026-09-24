// SPDX-License-Identifier: Apache-2.0

/*
 * Stub for the MediaTek netdagent HIDL interface. Method signatures follow the
 * MediaTek hidl-gen output; argument names are ours.
 */
package vendor.mediatek.hardware.netdagent.V1_0;

import android.os.IHwBinder;
import android.os.IHwInterface;
import android.os.RemoteException;

public interface INetdagent extends IHwInterface {
    String kInterfaceName = "vendor.mediatek.hardware.netdagent@1.0::INetdagent";

    boolean dispatchNetdagentCmd(String cmd) throws RemoteException;

    /**
     * Stub: netdagent pushes IMS PDN routing rules on newer MediaTek vendors and
     * is absent on legacy vendors. The donor null-checks the result and skips.
     */
    static INetdagent getService() throws RemoteException {
        android.util.Log.w("ImsHidlStub",
                "INetdagent.getService() -> null (no HIDL netdagent on this vendor)");
        return null;
    }

    @Override
    default IHwBinder asBinder() {
        return null;
    }
}
