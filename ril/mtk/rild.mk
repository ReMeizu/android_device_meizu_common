# SPDX-License-Identifier: Apache-2.0
# Both vendor stacks use the same property helper and dual-SIM daemon.
LOCAL_MODULE := rild
LOCAL_PROPRIETARY_MODULE := true
LOCAL_MODULE_RELATIVE_PATH := hw
LOCAL_SRC_FILES := ../../../common/ril/mtk/rild.c
LOCAL_SHARED_LIBRARIES := liblog libcutils libutils libril libdl
LOCAL_STATIC_LIBRARIES := rild-prop-md1
LOCAL_WHOLE_STATIC_LIBRARIES := librilutils
LOCAL_C_INCLUDES += \
    $(LOCAL_PATH)/../include \
    device/meizu/common/ril/mtk/include \
    system/core/libcutils/include
LOCAL_CFLAGS += -DANDROID_MULTI_SIM -DANDROID_SIM_COUNT_2 -DRIL_SHLIB
