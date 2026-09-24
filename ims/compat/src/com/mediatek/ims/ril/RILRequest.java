// SPDX-License-Identifier: Apache-2.0

/*
 * Re-implementation of com.mediatek.ims.ril.RILRequest, which the donor uses
 * but does not ship. Fields and methods match the donor's use sites and a
 * prebuilt build of it; the bodies follow AOSP RILRequest (pooled requests,
 * random serial start, CommandException delivered through mResult).
 */
package com.mediatek.ims.ril;

import android.os.AsyncResult;
import android.os.Message;
import android.os.WorkSource;
import android.telephony.Rlog;

import com.android.internal.telephony.CommandException;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public class RILRequest {
    static final String LOG_TAG = "IMS-RilRequest";

    static final int MAX_POOL_SIZE = 4;

    private static Object sPoolSync = new Object();
    private static RILRequest sPool = null;
    private static int sPoolSize = 0;

    private static final Random sRandom = new Random();
    private static AtomicInteger sNextSerial = new AtomicInteger(sRandom.nextInt(Integer.MAX_VALUE));

    /**
     * The donor keeps INVALID_WAKELOCK on ImsRILAdapter, which the replacement
     * adapter does not re-export. Same value, declared locally.
     */
    static final int INVALID_WAKELOCK = -1;

    int mSerial;
    int mRequest;
    Message mResult;
    RILRequest mNext;
    int mWakeLockType;
    WorkSource mWorkSource;
    String mClientId;
    long mStartTimeMs;

    private RILRequest() {
    }

    /** Serial number of this request, as a log-friendly string. */
    String serialString() {
        // Match AOSP: fixed width so radio logs line up.
        StringBuilder sb = new StringBuilder(8);
        String sn = Integer.toString(mSerial % 10000);
        sb.append('[');
        for (int i = 0, s = 4 - sn.length(); i < s; i++) {
            sb.append('0');
        }
        sb.append(sn);
        sb.append(']');
        return sb.toString();
    }

    static RILRequest obtain(int request, Message result) {
        RILRequest rr = null;

        synchronized (sPoolSync) {
            if (sPool != null) {
                rr = sPool;
                sPool = rr.mNext;
                rr.mNext = null;
                sPoolSize--;
            }
        }
        if (rr == null) {
            rr = new RILRequest();
        }

        rr.mSerial = sNextSerial.getAndIncrement();
        rr.mRequest = request;
        rr.mResult = result;
        rr.mWakeLockType = INVALID_WAKELOCK;
        rr.mWorkSource = null;
        rr.mClientId = null;
        rr.mStartTimeMs = android.os.SystemClock.elapsedRealtime();

        if (result != null && result.getTarget() == null) {
            throw new NullPointerException("Message target must not be null");
        }
        return rr;
    }

    static RILRequest obtain(int request, Message result, WorkSource workSource) {
        RILRequest rr = obtain(request, result);
        if (workSource != null) {
            rr.mWorkSource = workSource;
            rr.mClientId = String.valueOf(workSource.get(0)) + ":" + workSource.getName(0);
        } else {
            Rlog.e(LOG_TAG, "null workborce error for request " + request);
        }
        return rr;
    }

    static void resetSerial() {
        sNextSerial.set(sRandom.nextInt(Integer.MAX_VALUE));
    }

    /** Return this request to the free list. */
    void release() {
        synchronized (sPoolSync) {
            if (sPoolSize < MAX_POOL_SIZE) {
                mNext = sPool;
                sPool = this;
                sPoolSize++;
                mResult = null;
                mWakeLockType = INVALID_WAKELOCK;
                mWorkSource = null;
                mClientId = null;
            }
        }
    }

    void onError(int error, Object ret) {
        CommandException ex = CommandException.fromRilErrno(error);

        Rlog.d(LOG_TAG, serialString() + "< " + mRequest + " error: " + ex + " ret=" + ret);

        if (mResult != null) {
            AsyncResult.forMessage(mResult, ret, ex);
            mResult.sendToTarget();
        }
    }
}
