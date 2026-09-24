# SPDX-License-Identifier: Apache-2.0
#
# Hand-written stand-ins for the MediaTek vendor HIDL Java bindings used by the
# donor source:
#   vendor.mediatek.hardware.radio@3.x::IRadio
#   vendor.mediatek.hardware.imsa@1.0::IImsa
#   vendor.mediatek.hardware.netdagent@1.0::INetdagent
# Legacy vendors have no such HIDL services and expose the same functions over
# the rild-ims and volte_imsm sockets. IImsa is backed by ImsaChannel (the
# volte_imsm socket); the other types are stubs.
LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE := mtk-ims-hidl-stubs
LOCAL_MODULE_TAGS := optional
LOCAL_SRC_FILES := $(call all-java-files-under, src)

include $(BUILD_STATIC_JAVA_LIBRARY)
