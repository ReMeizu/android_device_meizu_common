# MediaTek IMS service for legacy MT67xx vendors

The MediaTek Android 9 ImsService (package `com.mediatek.ims`), ported to
LineageOS 20 for devices whose MediaTek vendor blobs predate HIDL radio
(Nougat and Marshmallow generation). It provides VoLTE over the vendor IMS
stack (`mtkmal`, `volte_*` daemons) through the `rild-ims` and `volte_imsm`
sockets instead of the HIDL interfaces the upstream source expects.

Built as the privileged app `MtkImsService`.

## Layout

| Path | Contents |
|---|---|
| `donor/` | Upstream MediaTek ImsService source, see `donor/UPSTREAM`. |
| `src/` | Replacements for donor files excluded in `Android.mk` (`IMS_EXCLUDE`), including the `rild-ims` transport. |
| `src-m/` | Replacements used for Marshmallow vendors (`IMS_VENDOR_GEN := m`). |
| `compat/` | MediaTek framework types the donor imports (`mtk-ims-compat`). |
| `hidl-stubs/` | MediaTek vendor HIDL types; `IImsa` is backed by the `volte_imsm` socket (`mtk-ims-hidl-stubs`). |
| `res-default/` | Default resources missing from the donor source. |

## Usage

In the device makefile:

```
$(call inherit-product, device/meizu/common/ims/ims.mk)
```

In `BoardConfig.mk`, select the vendor generation:

```
IMS_VENDOR_GEN := n   # Nougat vendor (default)
IMS_VENDOR_GEN := m   # Marshmallow vendor
```

The device tree also provides:

- privapp permissions for `com.mediatek.ims`;
- `libwfo_jni.so` in `/vendor/etc/public.libraries.txt`;
- an overlay setting `config_ims_mmtel_package` to `com.mediatek.ims`;
- the vendor IMS stack, its properties and sepolicy.

## Properties

| Property | Default | Description |
|---|---|---|
| `persist.vendor.ims_service.single_transport` | `true` | Only the main capability phone opens `rild-ims` (the socket accepts a single client). `false` gives every phone its own transport. |
| `persist.vendor.ims_service.modem_kick` | `true` | Re-run `AT+EIMS=0/1` once the vendor daemons are up so the modem redoes the IMS handshake. |
| `persist.vendor.ims_service.auto_recover` | `true` | Restart the vendor IMS stack when a registered IMS drops. |
| `persist.vendor.ims_service.reg_watch_idle_min` | `10` | Minutes between registration recovery attempts after the initial burst; `0` stops after the burst. |
| `persist.vendor.ims_service.kick_ril` | `false` | Also send `SET_IMS_ENABLE` over `rild-ims` during the modem kick. |
| `persist.vendor.ims_service.pdn_holder` | `false` | Request the IMS PDN from the app instead of waiting for the vendor's `PDN_ACT_REQ`. |

On debuggable builds, holders of `android.permission.DUMP` can replay an IMSA
event with `am broadcast -a com.mediatek.ims.DEBUG_EVENT --ei id <event>`.

## Limitations

Implemented: IMS registration and VoLTE voice calls. Not implemented: SMS over
IMS, video calls, Wi-Fi calling, XCAP/UT supplementary services.

## Devices

- Meizu MX6 (m95), `IMS_VENDOR_GEN := n`
- Meizu M5c (m5c), `IMS_VENDOR_GEN := m`

## Licensing

- `donor/` is MediaTek source obtained from
  https://github.com/CyberJalagam/ImsService. MediaTek retains copyright and
  the files are subject to the MediaTek license terms stated in their headers;
  see the file headers and `donor/NOTICE`.
- `src/ImsService.java`, `src/ImsApp.java`, `src/MtkDynamicImsService.java` and
  `src/plugin/impl/LegacyComponentFactoryBase.java` (under
  `src/com/mediatek/ims/`) are modified copies of donor files and carry the
  same MediaTek headers and terms.
- `compat/src/com/android/ims/ImsServiceBase.java` is AOSP code under the
  Apache License 2.0.
- All other files in `src/`, `src-m/`, `compat/`, `hidl-stubs/` and the
  makefiles are Apache-2.0 (`SPDX-License-Identifier: Apache-2.0`). The
  `compat/` and `hidl-stubs/` types reproduce MediaTek interface names,
  signatures and constant values for compatibility with the donor source.
- `res-default/` holds default resource values taken from a prebuilt build of
  the donor source.

See `NOTICE`.
