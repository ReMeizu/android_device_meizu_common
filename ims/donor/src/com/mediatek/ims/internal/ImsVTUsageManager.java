/* Copyright Statement:
 *
 * This software/firmware and related documentation ("MediaTek Software") are
 * protected under relevant copyright laws. The information contained herein
 * is confidential and proprietary to MediaTek Inc. and/or its licensors.
 * Without the prior written permission of MediaTek inc. and/or its licensors,
 * any reproduction, modification, use or disclosure of MediaTek Software,
 * and information contained herein, in whole or in part, shall be strictly prohibited.
 */
/* MediaTek Inc. (C) 2010. All rights reserved.
 *
 * BY OPENING THIS FILE, RECEIVER HEREBY UNEQUIVOCALLY ACKNOWLEDGES AND AGREES
 * THAT THE SOFTWARE/FIRMWARE AND ITS DOCUMENTATIONS ("MEDIATEK SOFTWARE")
 * RECEIVED FROM MEDIATEK AND/OR ITS REPRESENTATIVES ARE PROVIDED TO RECEIVER ON
 * AN "AS-IS" BASIS ONLY. MEDIATEK EXPRESSLY DISCLAIMS ANY AND ALL WARRANTIES,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE IMPLIED WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE OR NONINFRINGEMENT.
 * NEITHER DOES MEDIATEK PROVIDE ANY WARRANTY WHATSOEVER WITH RESPECT TO THE
 * SOFTWARE OF ANY THIRD PARTY WHICH MAY BE USED BY, INCORPORATED IN, OR
 * SUPPLIED WITH THE MEDIATEK SOFTWARE, AND RECEIVER AGREES TO LOOK ONLY TO SUCH
 * THIRD PARTY FOR ANY WARRANTY CLAIM RELATING THERETO. RECEIVER EXPRESSLY ACKNOWLEDGES
 * THAT IT IS RECEIVER'S SOLE RESPONSIBILITY TO OBTAIN FROM ANY THIRD PARTY ALL PROPER LICENSES
 * CONTAINED IN MEDIATEK SOFTWARE. MEDIATEK SHALL ALSO NOT BE RESPONSIBLE FOR ANY MEDIATEK
 * SOFTWARE RELEASES MADE TO RECEIVER'S SPECIFICATION OR TO CONFORM TO A PARTICULAR
 * STANDARD OR OPEN FORUM. RECEIVER'S SOLE AND EXCLUSIVE REMEDY AND MEDIATEK'S ENTIRE AND
 * CUMULATIVE LIABILITY WITH RESPECT TO THE MEDIATEK SOFTWARE RELEASED HEREUNDER WILL BE,
 * AT MEDIATEK'S OPTION, TO REVISE OR REPLACE THE MEDIATEK SOFTWARE AT ISSUE,
 * OR REFUND ANY SOFTWARE LICENSE FEES OR SERVICE CHARGE PAID BY RECEIVER TO
 * MEDIATEK FOR SUCH MEDIATEK SOFTWARE AT ISSUE.
 *
 * The following software/firmware and/or related documentation ("MediaTek Software")
 * have been modified by MediaTek Inc. All revisions are subject to any receiver's
 * applicable license agreements with MediaTek Inc.
 */

package com.mediatek.ims.internal;

// for Data usage
import android.telephony.TelephonyManager;
import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkInfo;
import android.net.NetworkCapabilities;
import android.os.INetworkManagementService;
import android.os.IBinder;
import android.os.ServiceManager;
import android.os.RemoteException;
import android.os.PersistableBundle;
import java.util.Objects;

import com.mediatek.ims.common.SubscriptionManagerHelper;

// for judge if need count usage
import android.telephony.CarrierConfigManager;
import android.os.SystemProperties;
import com.mediatek.internal.telephony.RadioCapabilitySwitchUtil;

import android.os.RegistrantList;

import android.content.Context;

import android.util.Log;

import com.mediatek.ims.internal.ImsVTProviderUtil;

public class ImsVTUsageManager {

    public static class ImsVTUsage {

        private long                                mLTEUsage;
        private long                                mWifiUsage;

        public ImsVTUsage() {
            mLTEUsage = 0;
            mWifiUsage = 0;
        }

        public long getLteUsage() {
            return mLTEUsage;
        }

        public long getWifiUsage() {
            return mWifiUsage;
        }

        public void setLteUsage(long usage) {
            mLTEUsage = usage;
        }

        public void setWifiUsage(long usage) {
            mWifiUsage = usage;
        }
    }

    static final String                         TAG = "ImsVT Usage";

    public int                                  mId;
    protected int                               mSimId;

    private Context                             mContext;

    private ImsVTUsage                          mInitialUsage;
    private ImsVTUsage                          mUsage;
    public ImsVTProviderUtil                    mVTProviderUtil = ImsVTProviderUtil.getInstance();

    private boolean                             mNeedReportDataUsage = true;
    private RegistrantList mDataUsageUpdateRegistrants = new RegistrantList();

    public ImsVTUsageManager() {
        mUsage = new ImsVTUsage();
    }

    public void setId(int id) {
        mId = id;
    }

    public void setSimId(int simId) {
        mSimId = simId;
    }

    public void setInitUsage(ImsVTUsage initUsage) {
        mInitialUsage = initUsage;
    }

    public void setContext(Context context) {
        mContext = context;
    }

    public ImsVTUsage requestCallDataUsage() {

        Log.d(TAG, "[ID=" + mId + "] [onRequestCallDataUsage] Start");

        if (!canRequestDataUsage()) {
            return null;
        }

        // ====================================================================
        // get IMS/WIFI Interface and data from CONNECTIVITY SERVICE
        //
        String mActiveImsIface = "";
        String mActiveWifiIface = "";

        String subIdStr = "" + SubscriptionManagerHelper.getSubIdUsingPhoneId(mSimId);
        ConnectivityManager sConnMgr = (ConnectivityManager) mVTProviderUtil.mContext.getSystemService(Context.CONNECTIVITY_SERVICE);
        Network [] nets = sConnMgr.getAllNetworks();
        NetworkInfo nwInfo;

        if (null != nets) {

            for (Network net : nets) {

                nwInfo = sConnMgr.getNetworkInfo(net);

                if (nwInfo != null && nwInfo.isConnected() ) {

                    NetworkCapabilities netCap = sConnMgr.getNetworkCapabilities(net);

                    if (null == netCap) {
                        Log.d(TAG, "[onRequestCallDataUsage] netCap = null");
                        continue;
                    }

                    Log.d(TAG, "[onRequestCallDataUsage] nwInfo:" + nwInfo.toString() +
                            ", checking net=" + net + " cap=" + netCap);

                    if (null != sConnMgr.getLinkProperties(net)) {
                        if (netCap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                            mActiveWifiIface = sConnMgr.getLinkProperties(net).getInterfaceName();
                            Log.d(TAG, "[onRequestCallDataUsage] mActiveWifiIface=" + mActiveWifiIface);

                        } else if (netCap.hasCapability(NetworkCapabilities.NET_CAPABILITY_IMS)) {
                            String networkSpecifier = "" + netCap.getNetworkSpecifier();
                            if (!subIdStr.equals(networkSpecifier)) {
                                Log.d(TAG, "[onRequestCallDataUsage] Get Ims interface with different sub, " +
                                        "net=" + net + " specifier=" + networkSpecifier + " sub=" + subIdStr +
                                        "specifier.length=" + networkSpecifier.length() + " sub.length=" +
                                        subIdStr.length());
                                continue;
                            }
                            mActiveImsIface = sConnMgr.getLinkProperties(net).getInterfaceName();
                            Log.d(TAG, "[onRequestCallDataUsage] mActiveImsIface=" + mActiveImsIface);

                        } else {
                            Log.d(TAG, "[onRequestCallDataUsage] netCap neither contain WIF nor LTE.");
                        }
                    } else {
                        Log.e(TAG, "[onRequestCallDataUsage] sConnMgr.getLinkProperties(net) = NULL");
                    }
                }
            }

            if ("" == mActiveImsIface) {
                Log.e(TAG, "[onRequestCallDataUsage] mActiveImsIface is empty");
                return null;
            }

        } else {
            Log.d(TAG, "[onRequestCallDataUsage] getAllNetworks returns null.");
            return null;
        }

        // Port: ViLTE data usage accounting is not ported. It used
        // INetworkManagementService.getNetworkStatsUidDetail(), removed in
        // Android 11; NetworkStatsManager would need a rewrite of this method.
        // It only reports video call traffic, and callers already handle null.
        Log.d(TAG, "[onRequestCallDataUsage] ViLTE usage accounting is not ported to A11");
        return null;
    }

    private boolean canRequestDataUsage() {
        Log.d(TAG, "[canRequestDataUsage]");

        boolean forceRequest = SystemProperties.get("persist.vendor.vt.data_simulate").equals("1");
        if (forceRequest) {
            return true;
        }

        int subId = SubscriptionManagerHelper.getSubIdUsingPhoneId(mSimId);

        boolean ignoreDataEnabledChanged = getBooleanCarrierConfig(
                mVTProviderUtil.mContext,
                CarrierConfigManager.KEY_IGNORE_DATA_ENABLED_CHANGED_FOR_VIDEO_CALLS,
                subId);

        if (mNeedReportDataUsage && ignoreDataEnabledChanged) {

            Log.d(TAG, "[canRequestDataUsage] set dataUsage as false");
            mNeedReportDataUsage = false;
        }

        return mNeedReportDataUsage;
    }

    private boolean getBooleanCarrierConfig(Context context, String key, int subId) {

        CarrierConfigManager configManager = (CarrierConfigManager) context.getSystemService(Context.CARRIER_CONFIG_SERVICE);

        PersistableBundle carrierConfig = null;

        if (configManager != null) {
            carrierConfig = configManager.getConfigForSubId(subId);
        }

        if (carrierConfig != null) {
            return carrierConfig.getBoolean(key);
        } else {
            // Return static default defined in CarrierConfigManager.
            return CarrierConfigManager.getDefaultConfig().getBoolean(key);
        }
    }

    // Port: getTaggedSnapshot(NetworkStats, ...) removed. Its only caller was the
    // ViLTE usage block above, and the NetworkStats internals it used are hidden
    // in the connectivity module.
}

