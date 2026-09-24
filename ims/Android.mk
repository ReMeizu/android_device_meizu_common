# SPDX-License-Identifier: Apache-2.0
#
# MediaTek Android 9 ImsService ported to legacy MT67xx vendors.
#
# donor/ is the upstream MediaTek source (see donor/UPSTREAM). The donor talks
# HIDL (vendor.mediatek.hardware.radio@3.x, imsa@1.0); legacy vendors offer the
# same functions over the rild-ims and volte_imsm sockets, bridged in src/ and
# hidl-stubs/. Devices enable it by inheriting ims.mk.
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE_TAGS := optional

# Donor sources
LOCAL_SRC_FILES := $(call all-java-files-under, donor/src)
LOCAL_SRC_FILES += $(call all-java-files-under, donor/ext/src)

# Donor files replaced by a port in src/ are excluded here.
# The donor HIDL transport needs vendor.mediatek.hardware.radio@3.10+, which
# legacy vendors do not provide. src/com/mediatek/ims/ril/ImsRILAdapter.java
# replaces all five files.
IMS_EXCLUDE := \
    donor/src/com/mediatek/ims/ril/ImsRILAdapter.java \
    donor/src/com/mediatek/ims/ril/ImsRadioResponse.java \
    donor/src/com/mediatek/ims/ril/ImsRadioResponseBase.java \
    donor/src/com/mediatek/ims/ril/ImsRadioIndication.java \
    donor/src/com/mediatek/ims/ril/ImsRadioIndicationBase.java

# Wi-Fi calling dispatcher: needs MediaTek-only TelephonyIntents constants.
# Wi-Fi calling is not supported; src/.../WfcDispatcher.java is a stub.
IMS_EXCLUDE += \
    donor/src/com/mediatek/ims/internal/WfcDispatcher.java
IMS_EXCLUDE += \
    donor/src/com/mediatek/ims/ImsApp.java
IMS_EXCLUDE += \
    donor/src/com/mediatek/ims/MtkDynamicImsService.java
IMS_EXCLUDE += \
    donor/src/com/mediatek/ims/ImsService.java
# Replaced so makeImsUt() returns the platform stub instead of null.
IMS_EXCLUDE += \
    donor/src/com/mediatek/ims/plugin/impl/LegacyComponentFactoryBase.java
LOCAL_SRC_FILES := $(filter-out $(IMS_EXCLUDE),$(LOCAL_SRC_FILES))
LOCAL_SRC_FILES += $(call all-java-files-under, src)

# MediaTek vendor generation behind rild-ims and the MAL, set in BoardConfig:
# "n" (default) for Nougat vendors, "m" for Marshmallow vendors. They differ in
# the rild-ims request/URC numbers and in the libwfo_jni JNI signatures, so
# src-m/ replaces VendorGen and WifiOffloadService for "m".
ifeq ($(IMS_VENDOR_GEN),m)
IMS_GEN_M := \
    src/com/mediatek/ims/VendorGen.java \
    src/com/mediatek/wfo/impl/WifiOffloadService.java
LOCAL_SRC_FILES := $(filter-out $(IMS_GEN_M),$(LOCAL_SRC_FILES))
LOCAL_SRC_FILES += $(call all-java-files-under, src-m)
else ifneq ($(filter-out n,$(IMS_VENDOR_GEN)),)
$(error MtkImsService: IMS_VENDOR_GEN must be n or m, not '$(IMS_VENDOR_GEN)')
endif

LOCAL_MANIFEST_FILE := donor/AndroidManifest.xml

# res-default/ holds the default values; the upstream default resource
# directory is not part of the donor source. donor/res has mcc/mnc overlays.
# The last LOCAL_RESOURCE_DIR entry is the base, so res-default must be last.
LOCAL_RESOURCE_DIR := $(LOCAL_PATH)/donor/res $(LOCAL_PATH)/res-default

LOCAL_JAVA_LIBRARIES := telephony-common ims-common
LOCAL_STATIC_JAVA_LIBRARIES := mtk-ims-compat mtk-ims-hidl-stubs
# libwfo_jni.so is a vendor prebuilt; its Java class lives in src/.../wfo/impl.
LOCAL_USES_LIBRARIES :=
# The manifest declares four optional MediaTek plugin libraries that are not
# built here. With dexpreopt the build checks <uses-library> against this list,
# which must match the manifest order. Missing libraries are filtered out.
LOCAL_OPTIONAL_USES_LIBRARIES := \
    com.mediatek.op.ims.common \
    com.mediatek.ims.oemplugin \
    com.mediatek.ims.plugin \
    com.mediatek.ims.legacy

LOCAL_PACKAGE_NAME := MtkImsService
# donor/ is MediaTek source under the license stated in its file headers.
LOCAL_LICENSE_KINDS := legacy_proprietary
LOCAL_LICENSE_CONDITIONS := by_exception_only not_allowed proprietary
LOCAL_NOTICE_FILE := $(LOCAL_PATH)/donor/NOTICE
LOCAL_PRIVATE_PLATFORM_APIS := true
LOCAL_CERTIFICATE := platform
LOCAL_PRIVILEGED_MODULE := true
LOCAL_JAVACFLAGS := -Xmaxerrs 100000
LOCAL_PROGUARD_ENABLED := disabled

include $(BUILD_PACKAGE)

include $(call all-makefiles-under,$(LOCAL_PATH))
