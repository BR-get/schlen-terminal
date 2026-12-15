# 资产清单（审计阶段 A）

生成时间：2026-12-15。此表覆盖当前仓库 prebuilt/ 中纳入 APK 或构建输入的资产；SHA256 为完整值喵。

迁移原则：运行时环境/共享包/离线包全部迁移到 BR-get/schlen-assets Releases 并写入 Manifest；APK 仅保留 native 可执行与库喵。

### prebuilt/qemu/guest

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| alpine-root.qcow2 | 105775104 | 9faa60ba3a87ede9d6453f458d65a66ba7f191a7361a5b2eb0e72f6c37d8b6a2 | QEMU Guest 运行时资产 | Alpine Linux 各包许可；需附 Alpine 许可证/来源清单 | BR-get/schlen-assets (按需下载) |
| config-virt | 163673 | a3cec8856146f6d3638db126936ce13f32c42a2ba4cbfbbe977ba582e1f826aa | QEMU Guest 运行时资产 | Alpine Linux 各包许可；需附 Alpine 许可证/来源清单 | BR-get/schlen-assets (按需下载) |
| initramfs-virt | 9912247 | 1088564eabf05d43a1c2d17cd04a02bab2386d1c60b10d8d6edc40fac450290a | QEMU Guest 运行时资产 | Alpine Linux 各包许可；需附 Alpine 许可证/来源清单 | BR-get/schlen-assets (按需下载) |
| vmlinuz-virt | 11067904 | fac19d8a244a8bf921081ff993c299220f9eafe2410343cc9c217a745eeeaa43 | QEMU Guest 运行时资产 | Alpine Linux 各包许可；需附 Alpine 许可证/来源清单 | BR-get/schlen-assets (按需下载) |

小计：4 个文件，126918928 bytes（121.04 MiB）

### prebuilt/qemu/guest-extras

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| alpine-minirootfs-3.25.0-aarch64.tar.gz | 4043683 | d5b86450b26f7c28fd3a9384615e5b7054d1fb16addcabd8444478598dfb7672 | QEMU 额外镜像/模块 | Alpine 许可 | BR-get/schlen-assets（或归档，不入 APK） (按需/归档) |
| modloop-virt | 17272832 | 460f9c58f4b86396704ba2149aa4cd3a5048048376ff79aa95bf35cab560c99f | QEMU 额外镜像/模块 | Alpine 许可 | BR-get/schlen-assets（或归档，不入 APK） (按需/归档) |

小计：2 个文件，21316515 bytes（20.33 MiB）

### prebuilt/agent-packages

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| freehand-0.1.5-aarch64-musl-alpine.tar.zst | 10322122 | bd410a1f76a272f6e8e57db751800844167c6fa9fb795ebe4edf59df797c43a6 | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |
| freehand-0.1.5.manifest.json | 734 | 66eb72c6d6b002d7fa046be771d90e3c0cee9ffdeda8e13e091c45f0bc188b97 | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |
| grok-build-1.0.45-aarch64-musl-alpine.tar.zst | 75890470 | 03d7d7a2bd93ef2f733d88700c461dc98af8b524fc605c33f8529da1aae5554b | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |
| grok-build-1.0.45.manifest.json | 697 | 1ac19a21acd319d24c1b94f4f5de0f5c287bddc39d2888bd63940189bf96f3b7 | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |
| opencode-2.5.1-aarch64-musl-alpine.tar.zst | 102603554 | 8e11c559cf02836831ea4d4c576d35dda20647cffbd75fef4c8fa3af014fe5f1 | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |
| opencode-2.5.1.manifest.json | 693 | 6dde28b12f60b487cdec17a62b7027786f2cdc92f2e9274cf1e8c7ec3728cee0 | Agent 共享包 | 见各 manifest 与包内 licenses/；opencode MIT, grok-build Apache-2.0, freehand MIT | BR-get/schlen-assets (按需下载) |

小计：6 个文件，188818270 bytes（180.07 MiB）

### prebuilt/alpine-extra/openssh

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| bash-5.3.9-r2.apk | 542094 | f66ab988732e7c6bcf2c109515be8ea88b36fa78b496a1b84aa014a2da774569 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| bash-binsh-5.3.9-r2.apk | 1540 | a6ca1ef8c9866c091e03c7938400e6fd5394e0f29466b71d0481fd9f75b245e3 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| busybox-1.38.0-r9.apk | 527912 | 9ec4c152b81251fa39f8897a0c58843e5ba822447ace4413c23222be92e50c0b | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| libcrypto3-3.5.10-r0.apk | 2288414 | 9f0041b9f4cebf0399316e305523bf36cc68db124c4ccfec9de989c7bf39b4ae | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| libedit-20260512.3.1-r0.apk | 78207 | f0d24a63ce3425a2cd7db4a15b371e9abc10c3d6410ab1f0973b8081cf2d028b | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| libncursesw-6.6_p20261114-r0.apk | 163842 | 33a6a5597ced274e2db7de049b19a186444e166b405037646bf69e2280caa170 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| musl-1.2.6-r7.apk | 417720 | 1940044c6e276d36caa76b930eed6b091509c0e016c8bad63ca7f39937bc25ec | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| ncurses-terminfo-base-6.6_p20261114-r0.apk | 22566 | cd4968a52a48151b77f4b836dfe66e0126f84d8291c7253e2de8df69095cf478 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-10.6_p2-r0.apk | 138860 | 71abfef135567ae15c7d767215a7622fc05e1e729493b26094a56d570cdd2d28 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-client-common-10.6_p2-r0.apk | 844040 | 09e9237df1677e2e18a49a0635c54c4dc1d67bfc252936dd4e14e864644e2e57 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-client-default-10.6_p2-r0.apk | 357301 | e5d83c78dc712815b93a4c754a488c5ab9b7f2b85b090855174a5930c322f127 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-keygen-10.6_p2-r0.apk | 202579 | 22220b7aa5734be82521b725d991233091459b93f6ffc0d1956de545387f48de | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-server-10.6_p2-r0.apk | 948882 | dfc714538fd658e1518bfb19832f1d21db6aed38a0fbe2f794abbbd4f813088e | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-server-common-10.6_p2-r0.apk | 3182 | b11c5965728fd17b38e5d0b8bb9182763cfe5912be77bb763094c6bb0266a586 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| openssh-sftp-server-10.6_p2-r0.apk | 62761 | be9663c1ad681d05fdc96f7d0adb8d151fa3365622ba28495c2aed8513c23b13 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| readline-8.3.3-r1.apk | 129706 | cb6835c250e155df7dc6a183e676a01c7e8858c08119769c167dd64a397e79da | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |
| zlib-1.4-r0.apk | 55053 | dd5fd78f4a41e92bb11a06c8895dd1f751ed77b12b17a8e9df4a7920520f8bb0 | Alpine openssh 离线 APK | 逐包 .PKGINFO license 见 THIRD_PARTY_NOTICES | BR-get/schlen-assets (按需下载) |

小计：17 个文件，6784659 bytes（6.47 MiB）

### prebuilt/qemu/arm64-v8a

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| libandroid-shmem.so | 68089 | 04eb031e9f55b688046b0fc3c36c7c9774a1365e461254fb9a73c90f8682964b | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libandroid-support.so | 67865 | aadf46f6e8c869dd6d029bb73d0d0d5c54435f271ca468f327d0947ca2674197 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libfdt.so | 40904 | 3eb814cb8a4ba3cdb1801e648d691753dd02d1a9f81be1d3ebbb248a303fbe3d | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libffi.so | 87560 | 49033a36358ba50e00722687692eec72bdadf0bb897637f3ba0faa2b95d4a19d | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libgio-2.0.so | 2573025 | 9fee447592b7d764b6a4e8f9e5dab2ff49d8ab4930e060e8c42e70b0dc550cd5 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libglib-2.0.so | 1354873 | 1389607b48af6ca848047e9f85863c24b2a5ab8fcc7d6981e427c56618f6306e | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libgmodule-2.0.so | 134713 | e580a515abc26382ab13c8f98256bf3ecd70159c9089289d0059bed2ba71b022 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libgobject-2.0.so | 492529 | 9930a12dc69bef46bf7e56c4a381f3ab61be5aa0fd5166d60fcca7b4743f0368 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libiconv.so | 1083488 | a724d732f41a944e3ba62a6d2623b54a0dc91d5fa89ea0a00ffc249fac99708f | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libpcre2-8.so | 479984 | c377920ae65a2459379855f436d0fa794840e87f04102696998336b7134727b7 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libpixman-1.so | 566680 | 9255dc3246c20d3c70451f5cf1e1dec98ec28551642add6a9899c4594eba02d4 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libqemu-img.so | 2301553 | 09fb7b3eed7db82ddbf0bb00ea195a4a5e299eb3972bd1dd1d70c720521cf597 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libqemu-system-aarch64.so | 36127449 | 2fa69097049a239e7428c4e7e11f37e53622b37655377def0cb365a60b7056bd | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libslirp.so | 134321 | 86093801cd56caab1465aa2c1c63e1f5c105067387552a5f81b68bef8b007538 | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libz.so | 134297 | 65edcdeff66cef9e0cb92f945c97a0aaea31ea6a317d57305d8847ff9af2607d | QEMU native 可执行/依赖库 | QEMU GPL-2.0（需补源码/补丁/构建脚本）；动态依赖许可待逐库核对 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |

小计：15 个文件，45647330 bytes（43.53 MiB）

### prebuilt/proot/arm64-v8a

| 文件 | 大小 (bytes) | SHA256 | 类型 | 许可/说明 | 迁移目标 |
|---|---:|---|---|---|---|
| libproot.so | 782688 | 3be72d9cf5692256f4a1f449f653f88fb3aa181fc3d09b2f70c3de3bcb2aa265 | PRoot / loader native 库 | PRoot GPL-2.0-or-later；loader 自研/上游构建产物 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |
| libproot_loader.so | 19632 | f16e6c5d5d4e6aeecfd88ddcdd7ec5983fdb4b6c128dc894d06c7a376f42f74f | PRoot / loader native 库 | PRoot GPL-2.0-or-later；loader 自研/上游构建产物 | 保留在 APK / BR-get/schlen-runtime (保留 APK) |

小计：2 个文件，802320 bytes（0.77 MiB）

