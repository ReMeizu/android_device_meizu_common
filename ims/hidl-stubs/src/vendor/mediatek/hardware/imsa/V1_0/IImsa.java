// SPDX-License-Identifier: Apache-2.0

/*
 * MediaTek IImsa HIDL interface backed by the volte_imsm socket. Method
 * signatures follow the MediaTek hidl-gen output; argument names are ours.
 *
 * Legacy vendors publish no HIDL imsa service; mtkmal serves the same channel
 * on /dev/socket/volte_imsm. getService() opens that socket and returns an
 * ImsaChannel (com.mediatek.ims.port).
 */
package vendor.mediatek.hardware.imsa.V1_0;

import android.os.IHwBinder;
import android.os.IHwInterface;
import android.os.RemoteException;

import java.util.ArrayList;

public interface IImsa extends IHwInterface {
    String kInterfaceName = "vendor.mediatek.hardware.imsa@1.0::IImsa";

    void setResponseFunctions(IImsaIndication indication) throws RemoteException;

    void writeEvent(int requestId, int length, ArrayList<Byte> data) throws RemoteException;

    void writeInt(int value) throws RemoteException;

    void writeBytes(ArrayList<Byte> data) throws RemoteException;

    boolean linkToDeath(IHwBinder.DeathRecipient recipient, long cookie) throws RemoteException;

    boolean unlinkToDeath(IHwBinder.DeathRecipient recipient) throws RemoteException;

    /**
     * Opens the volte_imsm socket and returns an ImsaChannel, or null if mtkmal
     * is not up (the donor retries). serviceName is only logged.
     */
    static IImsa getService(String serviceName) throws RemoteException {
        return com.mediatek.ims.port.ImsaChannel.openOrNull(serviceName);
    }

    /** See getService(String). */
    static IImsa getService() throws RemoteException {
        return getService("default");
    }

    @Override
    default IHwBinder asBinder() {
        return null;
    }
}
