# SPDX-License-Identifier: Apache-2.0
# Include after CLEAR_VARS in the board's HIDL 1.0 libril module.
LOCAL_MODULE := libril
LOCAL_VENDOR_MODULE := true
LOCAL_SANITIZE := integer
LOCAL_SRC_FILES := \
    ril.cpp \
    ril_event.cpp \
    RilSapSocket.cpp \
    ril_service.cpp \
    ../../../common/ril/mtk/InitialAttach.cpp \
    ../../../common/ril/sap_service.cpp
LOCAL_CPPFLAGS += -DPB_ENABLE_MALLOC
LOCAL_STATIC_LIBRARIES := libprotobuf-c-nano-enable_malloc
LOCAL_C_INCLUDES += \
    $(LOCAL_PATH) \
    $(LOCAL_PATH)/../include \
    device/meizu/common/ril/mtk/include \
    external/nanopb-c \
    vendor/meizu/$(TARGET_DEVICE)/ril/libril
LOCAL_EXPORT_C_INCLUDE_DIRS := $(LOCAL_PATH)/../include
LOCAL_CFLAGS := -Wno-unused-parameter -DANDROID_SIM_COUNT_2 -DANDROID_MULTI_SIM -DMTK_HARDWARE
