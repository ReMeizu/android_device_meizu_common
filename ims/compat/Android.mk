# SPDX-License-Identifier: Apache-2.0
#
# MediaTek framework types imported by the donor source that are not present
# without the MediaTek telephony framework (mediatek-common, mediatek-framework,
# mediatek-telephony-base, mediatek-ims-common, wfo-common).
# Behaviour stubs are marked "Stub:".
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE := mtk-ims-compat
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under, src)
LOCAL_SRC_FILES += $(call all-Iaidl-files-under, aidl)
# com.android.ims.internal.* AIDL lives in frameworks/base/telephony/java
# (frameworks/opt/net/ims/src/java before Android 11). android/view/Surface.aidl
# lives in frameworks/native/aidl/gui and is needed by IImsVideoCallProvider.
LOCAL_AIDL_INCLUDES := $(LOCAL_PATH)/aidl frameworks/base/telephony/java frameworks/opt/net/ims/src/java \
    frameworks/native/aidl/gui
LOCAL_JAVA_LIBRARIES := telephony-common ims-common

include $(BUILD_STATIC_JAVA_LIBRARY)
