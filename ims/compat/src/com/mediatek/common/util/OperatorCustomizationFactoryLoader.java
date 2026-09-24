// SPDX-License-Identifier: Apache-2.0

/*
 * Stub of the MediaTek operator plugin loader (mediatek-common). The class
 * shape follows a prebuilt build of the donor source.
 *
 * The original loads a per-operator customization APK selected by
 * persist.vendor.operator.*. No such APKs are installed, so loadFactory()
 * returns null and the donor falls back to its default factory.
 */
package com.mediatek.common.util;

import android.content.Context;

import java.util.List;

public class OperatorCustomizationFactoryLoader {
    private static final String TAG = "OperatorCustomizationFactoryLoader";

    public static final String PROPERTY_OPERATOR_OPTR = "persist.vendor.operator.optr";
    public static final String PROPERTY_OPERATOR_SEG = "persist.vendor.operator.seg";
    public static final String PROPERTY_OPERATOR_SPEC = "persist.vendor.operator.spec";

    public static final String CUSTOM_APK_PATH = "/custom/app/";
    public static final String CUSTOM_JAR_PATH = "/custom/operator/libs/";
    public static final String SYSTEM_APK_PATH = "/system/app/";
    public static final String SYSTEM_JAR_PATH = "/system/operator/libs/";

    /** Stub: no operator customization packages are installed. */
    public static Object loadFactory(Context context, List<OperatorFactoryInfo> list) {
        android.util.Log.d(TAG, "Stub: loadFactory() -> null (no operator plugin APKs)");
        return null;
    }

    /** Stub: see loadFactory(Context, List). */
    public static synchronized Object loadFactory(Context context,
            List<OperatorFactoryInfo> list, int phoneId) {
        return loadFactory(context, list);
    }

    /**
     * Descriptor of one operator customization package. The donor uses all
     * three constructors.
     */
    public static class OperatorFactoryInfo {
        public String mLibName;
        public String mFactoryName;
        public String mPackageName;
        public String mOperator;
        public String mSegment;
        public String mSpecification;

        public OperatorFactoryInfo(String libName, String factoryName, String packageName,
                String operator) {
            this(libName, factoryName, packageName, operator, null, null);
        }

        public OperatorFactoryInfo(String libName, String factoryName, String packageName,
                String operator, String segment) {
            this(libName, factoryName, packageName, operator, segment, null);
        }

        public OperatorFactoryInfo(String libName, String factoryName, String packageName,
                String operator, String segment, String specification) {
            mLibName = libName;
            mFactoryName = factoryName;
            mPackageName = packageName;
            mOperator = operator;
            mSegment = segment;
            mSpecification = specification;
        }

        @Override
        public String toString() {
            return "OperatorFactoryInfo{lib=" + mLibName + ", factory=" + mFactoryName
                    + ", pkg=" + mPackageName + ", optr=" + mOperator
                    + ", seg=" + mSegment + ", spec=" + mSpecification + "}";
        }
    }
}
