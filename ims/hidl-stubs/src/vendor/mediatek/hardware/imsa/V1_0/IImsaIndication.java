// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IImsaIndication HIDL callback. The donor subclasses Stub
 * (ImsAdapter.ImsaIndication) and overrides readEvent() to receive Va events;
 * here ImsaChannel's socket reader calls readEvent() directly.
 */
package vendor.mediatek.hardware.imsa.V1_0;

import android.os.HwParcel;
import android.os.IHwBinder;
import android.os.IHwInterface;
import android.os.RemoteException;
import android.util.Log;

import java.util.ArrayList;

public interface IImsaIndication extends IHwInterface {
    String kInterfaceName = "vendor.mediatek.hardware.imsa@1.0::IImsaIndication";

    void readEvent(ArrayList<Byte> data, int requestId, int length) throws RemoteException;

    @Override
    default IHwBinder asBinder() {
        return null;
    }

    /**
     * Va event sink subclassed by the donor. No HIDL transport reaches it, so
     * onTransact() never fires and the death-watch methods are inert.
     */
    abstract class Stub extends android.os.HwBinder implements IImsaIndication {
        @Override
        public IHwBinder asBinder() {
            return this;
        }

        @Override
        public void onTransact(int code, HwParcel request, HwParcel reply, int flags)
                throws RemoteException {
            // No HIDL transport, so no transaction ever arrives.
        }

        // The socket EOF is watched on the ImsaChannel side. These are only
        // here because HwBinder leaves them abstract; linkToDeath() reports
        // false because no watch is armed.
        @Override
        public boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) {
            Log.d("ImsaInd",
                    "linkToDeath no-op on indication sink (death watched on channel EOF)");
            return false;
        }

        @Override
        public boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) {
            return false;
        }

        @Override
        public IHwInterface queryLocalInterface(String descriptor) {
            return kInterfaceName.equals(descriptor) ? this : null;
        }
    }
}
