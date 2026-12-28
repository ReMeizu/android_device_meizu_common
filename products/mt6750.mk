# Copyright (C) 2026 The LineageOS Project
# SPDX-License-Identifier: Apache-2.0
# M6 and M6T keep separate hardware files and vendor libraries.
MEIZU_MT6750_DEVICE := $(notdir $(LOCAL_PATH))

PRODUCT_SOONG_NAMESPACES += \
    $(LOCAL_PATH)

PRODUCT_AAPT_CONFIG := normal
PRODUCT_AAPT_PREF_CONFIG := xhdpi

DEVICE_PACKAGE_OVERLAYS += $(LOCAL_PATH)/overlay

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/rootdir/etc/fstab.mt6755:$(TARGET_COPY_OUT_RAMDISK)/fstab.mt6755 \
    $(LOCAL_PATH)/rootdir/etc/fstab.mt6755:$(TARGET_COPY_OUT_VENDOR)/etc/fstab.mt6755

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/rootdir/etc/ueventd.mt6755.rc:$(TARGET_COPY_OUT_VENDOR)/etc/ueventd.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.mt6755.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.mt6755.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.mt6755.usb.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.mt6755.usb.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).nvram.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).nvram.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).modem.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).modem.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).tee.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).tee.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).connectivity.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).connectivity.rc \
    $(LOCAL_PATH)/rootdir/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).thermal.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/hw/init.$(MEIZU_MT6750_DEVICE).thermal.rc \
    $(LOCAL_PATH)/rootdir/etc/init/init.$(MEIZU_MT6750_DEVICE).sensors.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/init.$(MEIZU_MT6750_DEVICE).sensors.rc

DEVICE_MANIFEST_FILE := $(LOCAL_PATH)/manifest.xml

PRODUCT_PACKAGES += \
    libwpa_client \
    wpa_supplicant \
    hostapd

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/wifi/wpa_supplicant.conf:$(TARGET_COPY_OUT_VENDOR)/etc/wifi/wpa_supplicant.conf \
    $(LOCAL_PATH)/wifi/p2p_supplicant.conf:$(TARGET_COPY_OUT_VENDOR)/etc/wifi/p2p_supplicant.conf

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/rootdir/etc/init/init.$(MEIZU_MT6750_DEVICE).wifi.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/init.$(MEIZU_MT6750_DEVICE).wifi.rc

PRODUCT_PACKAGES += \
    android.hardware.health@2.1-impl \
    android.hardware.health@2.1-service

PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.bluetooth.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.bluetooth.xml \
    frameworks/native/data/etc/android.hardware.bluetooth_le.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.bluetooth_le.xml \
    frameworks/native/data/etc/android.hardware.location.gps.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.location.gps.xml \
    frameworks/native/data/etc/android.hardware.opengles.aep.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.opengles.aep.xml \
    frameworks/native/data/etc/android.hardware.telephony.gsm.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.telephony.gsm.xml \
    frameworks/native/data/etc/android.hardware.touchscreen.multitouch.jazzhand.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.touchscreen.multitouch.jazzhand.xml \
    frameworks/native/data/etc/android.hardware.usb.host.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.usb.host.xml \
    frameworks/native/data/etc/android.hardware.wifi.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.wifi.xml \
    frameworks/native/data/etc/android.hardware.wifi.direct.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.wifi.direct.xml \
    frameworks/native/data/etc/handheld_core_hardware.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/handheld_core_hardware.xml

$(call inherit-product, $(LOCAL_PATH)/vendor-blobs.mk)

PRODUCT_PACKAGES += \
    lib$(MEIZU_MT6750_DEVICE)shim_netd_client \
    lib$(MEIZU_MT6750_DEVICE)shim_ssl \
    lib$(MEIZU_MT6750_DEVICE)shim_gui \
    lib$(MEIZU_MT6750_DEVICE)shim_ui \
    lib$(MEIZU_MT6750_DEVICE)shim_sf \
    lib$(MEIZU_MT6750_DEVICE)shim_utils \
    lib$(MEIZU_MT6750_DEVICE)shim_audioutils \
    lib$(MEIZU_MT6750_DEVICE)shim_region \
    lib$(MEIZU_MT6750_DEVICE)shim_net

PRODUCT_PACKAGES += \
    libstdc++.vendor \
    libgui_vendor \
    libgui_fwd_$(MEIZU_MT6750_DEVICE) \
    libcamera_client_vendor \
    libfs_mgr_shim_$(MEIZU_MT6750_DEVICE) \
    libtinycompress \
    libtinyxml \
    libalsautils

PRODUCT_PACKAGES += \
    android.hardware.graphics.allocator@2.0-impl \
    android.hardware.graphics.allocator@2.0-service \
    android.hardware.graphics.composer@2.1-service \
    android.hardware.graphics.mapper@2.0-impl-2.1 \
    android.hardware.memtrack@1.0-impl \
    android.hardware.memtrack@1.0-service \
    android.hardware.light@2.0-impl \
    android.hardware.light@2.0-service \
    android.hardware.vibrator@1.0-impl \
    android.hardware.vibrator@1.0-service \
    vibrator.default \
    android.hardware.audio.service \
    android.hardware.audio@6.0-impl \
    android.hardware.audio.effect@6.0-impl \
    android.hardware.keymaster@3.0-impl \
    android.hardware.keymaster@3.0-service \
    android.hardware.gatekeeper@1.0-service.software \
    android.hardware.drm@1.4-service.clearkey \
    android.hardware.gnss@1.0-impl \
    android.hardware.gnss@1.0-service \
    android.hardware.camera.provider@2.4-impl \
    android.hardware.camera.provider@2.4-service \
    android.hardware.sensors@1.0-impl \
    android.hardware.sensors@1.0-service
