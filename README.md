# Common tree for Meizu MediaTek devices (LineageOS 20.0)

Shared device support for Meizu phones on LineageOS 20.0.
Sync it to `device/meizu/common` with the matching device tree from the
[local manifests](https://github.com/ReMeizu/android_local_manifests_meizu).

## Product rules

| Products | Shared code | Board-specific inputs |
| --- | --- | --- |
| M2 Note and M5s | [MT6753 services and permissions](products/mt6753.mk) | Memtrack selection, USB, kernel and thermal policy |
| M6 and M6T | [MT6750 product](products/mt6750.mk) | Init scripts, overlays, Wi-Fi files and vendor libraries |
| M681 and L681 | [MT6755 HIDL packages](products/m3note-legacy.mk) | Kernel, init and feature declarations |
| M5c, MX6 and unified M3 Note | [AIDL Power HAL](power/fleet) and [audio defaults](audio/volume-and-routing.mk) | Power profiles, mixer and audio policies |
| M5c | [Bluetooth profile switches](bluetooth/profiles.mk) | Controller transport and address |

The power service is built in each product's Soong namespace. Edit
`configs/power/fleet_power.json` in the device tree to change its boost
duration, frequencies or driver paths. The M3 Note product keeps separate
audio policies for its M681 and L681 variants.

## Radio service

M5c, M3 Note and [MX6](https://github.com/ReMeizu/android_hardware_ril/tree/lineage-20.0)
share the [SIM Access Profile service](ril/sap_service.cpp). M5c and M3 Note
also share [HIDL 1.0 build rules and the radio daemon](ril/mtk). The M681
callback table includes a request acknowledgement slot. M5c uses the
socket entry point and a different initial attach APN layout. MX6 retains
its HIDL 1.1 interface and 32-bit nanopb field width.

## Platform patches

These devices run Nougat-era MediaTek vendor blobs on 3.18 and 4.9 kernels. A few things they need can only be
changed in the LineageOS platform itself. Those changes are kept as patches in `patches/<project path>/`.

`vendorsetup.sh` applies them when `build/envsetup.sh` is sourced, so the usual `breakfast` / `brunch` needs
nothing extra. A patch that is already in a project (same Change-Id, or the same change) is skipped, so
sourcing `envsetup.sh` again or after `repo sync` is safe. If a patch does not apply, the script prints the
patch and the project, leaves that project unchanged and goes on with the others; `repo sync -d <project>`
returns the project to the manifest revision.

| Project | Patches |
| --- | --- |
| `bionic` | null printf format from legacy vendor code |
| `frameworks/av` | vendor copy of `libcamera_client` for Nougat camera HALs, Marshmallow `getCameraInfo()` |
| `frameworks/base` | VINTF kernel check on legacy kernels; backported SystemUI and HWUI crash fixes |
| `frameworks/opt/telephony` | legacy MediaTek RIL: carrier privilege timeout, baseband property length, `setDataProfile` on IRadio < 1.4, `PhoneSwitcher` notification |
| `hardware/interfaces` | Nougat audio HAL ABI, legacy camera module claims and fixes, GNSS NMEA, consumer IR, HWC1 client target fence |
| `packages/modules/Bluetooth` | controllers that fail a later extended-features page |
| `system/core` | cgroup v1 fallback, f2fs on kernels without feature flags, literal socket names, `Thread::run` for vendor code |
| `system/linkerconfig` | sphal links for legacy Mali drivers |
| `system/netd` | kernels without `xt_bpf` revision 1 |

Each patch says in its message what it changes and why. Changes that only one of the devices needs are gated by
device properties or by what the kernel and the blobs provide.

## MediaTek IMS service

`ims/` provides `MtkImsService` (`ims/ims.mk`), shared by MediaTek devices that
require the legacy `com.mediatek.ims` service. See [ims/README.md](ims/README.md)
and [ims/NOTICE](ims/NOTICE).
