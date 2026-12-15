# Third-Party Notices（审计草稿）

本文件为阶段 A 审计草稿，记录当前 ST 仓库及后续 Winlator 引擎涉及的第三方组件喵。正式发布前应将本文件与相应许可证全文放入发布包/仓库 `THIRD_PARTY_NOTICES` 并补齐每个组件的版权声明与源码链接喵。

## 1. 第三方组件总表

| 组件 | 许可 | 来源 | 分发形态 | 当前状态 |
|---|---|---|---|---|
| PRoot | GPL-2.0-or-later | https://github.com/termux/proot （具体上游基线待 fork 审计确认） | `prebuilt/proot/arm64-v8a/libproot.so` + `third_party/proot` 源码 | 需补源码/构建/修改声明 |
| talloc | LGPL-3.0 | https://git.samba.org/?p=talloc.git | 静态编译进 PRoot 构建产物 | 需确认可重链接材料 |
| vtfx | Apache-2.0 | 上游 vtfx（精确 URL/commit 待补） | `third_party/vtfx` 源码（9 模块） | 需补 NOTICE/来源 |
| Unicode Character Database | Unicode License V3 | https://www.unicode.org/ | `third_party/vtfx/third_party_licenses/unicode/` | 已在 vtfx 目录内 |
| QEMU | GPL-2.0（部分 LGPL-2.1+，逐文件核对中） | https://www.qemu.org/ | `prebuilt/qemu/arm64-v8a/*.so`（已迁入 `schlen-runtime`） | 构建材料已归档到 `BR-get/qemu` `android/`（23 个补丁、setjmp、ndk-bin、build-android.sh、config/configure 日志）；15 个 .so 的 SHA256 与构建节点一致；patchelf 精确命令待补喵 |
| Alpine Linux Guest 运行时 | 多许可（逐包） | https://alpinelinux.org/ | `schlen-assets` `assets-v1` | 已从 `/lib/apk/db/installed` 导出 85 个包 / 27 种许可表达式，见 `docs/compliance/ALPINE_GUEST_PACKAGES.md` 与 `schlen-assets/ALPINE_GUEST_PACKAGES.md`喵 |
| OpenSSH / Alpine openssh 包组 | SSH-OpenSSH 等（逐包见下表） | https://www.openssh.com/ + Alpine | `prebuilt/alpine-extra/openssh/*.apk`（迁移到 `schlen-assets`） | 逐包清单已生成 |
| OpenCode | MIT | https://github.com/anomalyco/opencode | `schlen-assets` `agent-packages` | 包内 `licenses/OpenCode-LICENSE` 已确认存在喵 |
| Grok Build | Apache-2.0 | https://github.com/xai-org/grok-build | `schlen-assets` `agent-packages` | 包内 `licenses/GrokBuild-LICENSE` 与 `GrokBuild-THIRD-PARTY-NOTICES` 已确认存在喵 |
| FreeHand | MIT | https://github.com/microsoft/FreeHand | `schlen-assets` `agent-packages` | 包内 `licenses/FreeHand-LICENSE` 与 `FreeHand-THIRD_PARTY_NOTICES.md` 已确认存在；manifest source commit 固定为 `50ffa8842478ff61982d1b2b543fe8486412566c`（`v0.1.5` tag）喵 |
| Martian Mono | SIL OFL-1.1 | https://github.com/evilmartians/mono | `app/src/main/res/font/martian_mono_*` | `app/src/main/assets/fonts/OFL.txt` |
| Winlator | LGPL-2.1 | https://github.com/brunodev85/winlator | 计划 fork `BR-get/winlator` + `BR-get/winlator-app` | 阶段 D 处理 |
| Wine | LGPL-2.1-or-later | https://www.winehq.org/ | Winlator 资产（Wine/rootfs/prefix） | 待解包核对版本 |
| Box64 | MIT | https://github.com/ptitSeb/box64 | Wine 运行时资产 `box64-0.4.4.tzst` 等 | 待解包核对版本/许可 |
| glibc patches / Termux Pacman glibc packages | 待逐文件核对（LGPL-2.1+/GPL） | https://github.com/termux-pacman/glibc-packages | Winlator `glibc_patches/` 与 rootfs 资产 | 待审计 |
| Vortek / Gladio | LGPL-2.1 | github.com/brunodev85/vortek、gladio | 上游子模块，计划从 Schlen 分支移除 | 图形相关移除前保留上游声明 |
| AndroidX / Compose / Kotlin / Room / commons-compress / JUnit / Robolectric | Apache-2.0 / 其他（待报告确认） | Maven/Google | App 依赖 | 待生成 Gradle 许可报告 |

## 2. PRoot / talloc / vtfx 许可证文件现状

- `third_party/proot/COPYING`：GNU GPL Version 2 文本；上游声明需复核 `or-later` 条款喵。
- `third_party/talloc/LICENSE`：GNU LGPL Version 3 文本喵。
- `third_party/vtfx/LICENSE`：Apache License 2.0 文本；`third_party/vtfx/third_party_licenses/unicode/LICENSE` 为 Unicode License V3喵。
- 当前根仓无 `THIRD_PARTY_NOTICES`，拆分阶段需要生成正式版本并随 APK/资产包分发喵。

## 3. Alpine openssh 离线包

见 `AUDIT_MATRIX.md` 第 3 节逐包列表；发布时附完整包名、版本、许可标识、Alpine 来源 URL 与许可文本喵。

## 4. Winlator 相关（阶段 D 展开）

- Winlator 根仓、winlator-app、vortek、gladio 均为 **LGPL-2.1**喵。
- Wine 为 **LGPL-2.1-or-later**（需以实际资产内 LICENSE 为准）喵。
- Box64 为 **MIT**（需以实际资产内 LICENSE 为准）喵。
- `wine_addons`、`installable_components`、`glibc_patches`、`rootfs.tzst` 内可能含 Wine Mono/Gecko、MinGW 运行库、字体、系统 DLL 等，需在阶段 D 解包生成逐文件清单，禁止直接把未审计二进制放入 release喵。

## 5. 待补充项

- 生成 Gradle 依赖许可报告（AndroidX/Compose/Kotlin 等）喵。
- ~~从 QEMU Guest 镜像导出 `/lib/apk/db/installed` 生成 Alpine 逐包许可清单~~（已完成，85 包/27 种表达式）喵。
- ~~确认 Agent 共享包内 `licenses/` 文件实际存在~~（已完成）喵。
- 固定 FreeHand source commit（已完成 `v0.1.5` 对应 commit）；源 tarball SHA256 与重建哈希核对仍可继续喵。
- QEMU 构建材料已入 `BR-get/qemu`；PRoot、talloc、vtfx、Winlator fork 的源码发布/tag 记录已建立，仍可补充各自的 release 页面与材料说明喵。
