# SPDX-License-Identifier: Apache-2.0
# Keep the node paths and boost policy with the board selecting this service.
PRODUCT_PACKAGES += \
    android.hardware.power-service.meizu
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/power/fleet_power.json:$(TARGET_COPY_OUT_VENDOR)/etc/power/fleet_power.json
