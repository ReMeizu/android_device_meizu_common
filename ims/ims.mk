# SPDX-License-Identifier: Apache-2.0
#
# MediaTek IMS service for legacy MT67xx vendors.
# The device tree provides the privapp permissions, libwfo_jni.so in
# /vendor/etc/public.libraries.txt and the config_ims_mmtel_package overlay.
# BoardConfig sets IMS_VENDOR_GEN (see Android.mk).

PRODUCT_PACKAGES += MtkImsService
