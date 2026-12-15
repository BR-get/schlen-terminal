# 开源合规审计矩阵（阶段 A）

审计日期：2026-12-15
状态：审计清单初稿；尚未修改任何源代码/许可证文件；许可证元数据格式待审阅后决定喵。

## 1. 分级与义务标记

- **P0**：公开分发前必须处理，否则存在许可证义务缺口或源码不可得风险。
- **P1**：应在仓库拆分时同步完成（许可证文件、NOTICE、来源链接）。
- **P2**：后续 Winlator 功能阶段完成（权限/资产/流程完善）。

## 2. 组件审计矩阵

| 组件 | 位置 | 版本/基线 | 许可证（审计结论） | 来源 | 本地修改 | 主要分发义务 | 当前缺口 | 处理动作 | 优先级 |
|---|---|---|---|---|---|---|---|---|---|
| ST 自研代码 | 根仓 app/及本地模块 | 当前 HEAD `dc13a26` | 待加：Apache-2.0（已决策） | 本仓库 | 是 | 附 LICENSE、保留版权与变更声明、附 NOTICE（如有） | 根目录无 LICENSE；无文件级 SPDX；各待拆库无独立声明 | 拆分时在 5 个 ST 仓库加 Apache-2.0 LICENSE 与 README；按审计后格式补 SPDX/NOTICE | P1 |
| PRoot | `third_party/proot` + `prebuilt/proot/arm64-v8a/*` | vendored source + PIE/16KB/loader 适配 | GPL-2.0-or-later（`COPYING` 为 GPL-2.0 文本；or-later 需按上游源码头复核） | https://github.com/termux/proot / 上游 PRoot | 是（Android/16KB/PIE/loader 构建改动） | 提供完整对应源码、修改说明、构建脚本、GNU GPL 许可证文本；分发 binary 时附源码获取方式 | 仓库无根级 THIRD_PARTY_NOTICES；修改与构建脚本分散；无对应源码发布仓库 | 建 `BR-get/proot` `schlen/main` 保留上游历史与补丁，发布源码+tag；NOTICE 列明 GPL-2.0-or-later | P0 |
| talloc | `third_party/talloc`（静态链接进 proot_core） | vendored | LGPL-3.0（`third_party/talloc/LICENSE` 为 LGPLv3） | https://git.samba.org/?p=talloc.git | 待核对 | 附 LGPL-3.0 许可证、源码、构建/重新链接所需材料（静态链接需保留可替换/重链接方式） | 无独立 fork/源码发布说明；静态链接可重链接材料方案未定 | 建 `BR-get/talloc`；确认是否静态链接，若静态则提供目标文件/重链接构建脚本；NOTICE 列明 | P0 |
| vtfx | `third_party/vtfx`（9 个 Gradle 模块） | vendored | Apache-2.0（`third_party/vtfx/LICENSE`）；内嵌 Unicode 数据为 Unicode License V3（`third_party/vtfx/third_party_licenses/unicode/LICENSE`） | vtfx 上游（待补精确仓库 URL/commit） | 待核对 | 附 Apache-2.0、保留 NOTICE/归属声明、修改说明；Unicode 许可文本随附 | 无独立 vtfx 仓库/上游 commit 记录；NOTICE 未汇总 | 建 `BR-get/vtfx` `schlen/main`，补 `NOTICE` 与修改声明；确认 Apache-2.0 NOTICE 文件（上游若有） | P1 |
| QEMU | `prebuilt/qemu/arm64-v8a/` 15 个 `.so`（含 `libqemu-system-aarch64.so`、`libqemu-img.so`）+ 构建脚本/补丁位于外部构建机 | 11.1.4 | GPL-2.0（QEMU 整体；部分子目录 LGPL-2.1+，需按上游 `COPYING`/`COPYING.LIB` 逐目录核对） | https://www.qemu.org/ / qemu-11.1.4.tar.xz | 是（Termux/Android 补丁、16KB 对齐、libfdt 等） | 发布对应源码（含补丁与构建脚本）、GPL 许可证文本、修改声明；动态库与可执行均需对应源码获取方式 | 源码/补丁/构建脚本不在主仓，只有预编译 `.so`；缺少完整第三方动态库许可清单 | 建 `BR-get/qemu` `schlen/main`（上游历史+补丁+构建脚本），发布 release 源码包；逐 `.so` 核对来源与许可并填入 NOTICE | P0 |
| QEMU Guest Alpine 运行时 | `prebuilt/qemu/guest/*`、`prebuilt/qemu/guest-extras/*` | Alpine 3.25 / kernel 7.3.7-1-virt | Alpine 各软件包各自许可（内核 GPL-2.0-only、musl MIT、BusyBox GPL-2.0-only、OpenSSH SSH-OpenSSH 等；需从镜像内 `/lib/apk/db/installed` 导出逐包清单） | https://alpinelinux.org/ | 是（initramfs 注入模块、rootfs 配置/脚本） | 迁移到 `schlen-assets`；发布资产附逐包许可证清单、源码/镜像来源链接 | 当前无逐包许可清单；直接打入 APK | 从 Guest 镜像导出完整已安装包+许可证表到 `THIRD_PARTY_NOTICES`；资产迁移时附 license bundle | P1 |
| OpenCode 共享包 | `prebuilt/agent-packages/opencode-2.5.1-*` | 2.5.1（commit `216c0dd3…`） | MIT | https://github.com/anomalyco/opencode | 仅构建/包装，未改上游 | 附 MIT LICENSE 与版权声明；提供源码链接/commit；资产迁移 | 需确认包内 `licenses/OpenCode-LICENSE` 存在于最终 tar；需迁移出 APK | 验证包内许可文件；迁移至 `schlen-assets` manifest | P1 |
| Grok Build 共享包 | `prebuilt/agent-packages/grok-build-1.0.45-*` | 1.0.45（commit `2bdd1d6a…`） | Apache-2.0 | https://github.com/xai-org/grok-build | 仅构建/包装，未改上游 | 附 Apache-2.0、NOTICE（上游若有）、修改声明、源码链接 | 需确认包内 `licenses/` 内容；需迁移出 APK | 检查包内 THIRD_PARTY_NOTICES/LICENSE；迁移 manifest | P1 |
| FreeHand 共享包 | `prebuilt/agent-packages/freehand-0.1.5-*` | 0.1.5 | MIT（manifest 声明） | https://github.com/microsoft/FreeHand | 仅 wheel 收集/包装，未改上游 | 附 MIT LICENSE、版权声明；manifest 源代码 commit 目前为 `source-tarball`，需固定实际 commit/tarball hash | FreeHand manifest commit 字段未固定；需确认包内 license 文件；迁移出 APK | 记录源 tarball SHA256/对应 commit；检查包内许可；迁移 manifest | P1 |
| Alpine openssh 离线 APK（17 包） | `prebuilt/alpine-extra/openssh/*.apk` | Alpine 3.25 各包版本（见下） | 逐包许可（下表） | Alpine CDN 各上游项目 | 未修改 APK | 附逐包许可名称、许可证文本/链接与来源 URL；迁移出 APK | 无逐包许可文本文件；直接入 APK | 迁移 `schlen-assets`，附逐包许可证清单与 Alpine 来源 | P1 |
| 字体 Martian Mono | `app/src/main/res/font/martian_mono_*` + `app/src/main/assets/fonts/OFL.txt` | 随仓库 | SIL OFL-1.1 | https://github.com/evilmartians/mono | 未修改 | 随附 OFL.txt，保留字体名称保留条款 | 基本满足；纳入总 NOTICE | 加入总清单 | P2 |
| Winlator 根仓 | 待 fork `BR-get/winlator` | `v11.3.0` | LGPL-2.1（根 LICENSE） | https://github.com/brunodev85/winlator | 计划裁剪图形 | LGPL-2.1 许可证、衍生源码、修改声明、可重链接/安装信息材料 | 尚未 fork；无衍生声明与可重链接方案 | 见 `WINLATOR_AUDIT.md`；建 fork 与 `schlen/main` | P0 |
| Winlator App 子模块 | 待 fork `BR-get/winlator-app` | 根 tag `v11.3.0` 指向 commit `a030f552…`（需按 tag 重新核对） | LGPL-2.1 | https://github.com/brunodev85/winlator-app | 计划大幅裁剪/改造 | LGPL-2.1；衍生源码与修改说明；与 ST Apache-2.0 模块清晰隔离 | 未审计到文件级；图形资产/源码待删；可重链接方案待定 | 阶段 D 先出 `schlen/main`；保留许可证与 NOTICE | P0 |
| Winlator 子模块 vortek/gladio | 上游 submodule | tag 指向 `vortek b1730c5d…`、`gladio 116c0d14…` | LGPL-2.1 | github.com/brunodev85/vortek、gladio | 计划从 Schlen 分支移除 | 若不再分发则无需继续维护；上游历史保留在 fork 上游引用中 | 需确认移除后无残留引用 | 从 `schlen/main` 删子模块与相关构建/资源，保留上游 main/tags 说明 | P1 |
| Winlator 内 Wine / Box64 / glibc patches / wine_addons | 根仓目录 + `winlator-app` assets | v11.3.0 内容（待解压核对版本） | Wine LGPL-2.1+；Box64 MIT；glibc 相关 LGPL/GPL（待核对具体文件）；Wine Mono/Gecko 等按上游 | WineHQ、ptitSeb/box64、Termux Pacman glibc-patches 等 | 待核对 | 资产化后附逐组件 LICENSE/来源/源码；LGPL 源码与重链接材料 | 尚未解包核对每个资产内部 LICENSE；`rootfs.tzst`、`box64-0.4.4.tzst` 等未审计 | 阶段 A/D 解包资产提取 license 与版本，写入 NOTICE 与 `schlen-assets` | P0 |
| Android/Gradle 运行依赖 | Gradle 依赖（AndroidX、Compose、Kotlin、Room、commons-compress、Robolectric、JUnit 等） | 由 `gradle/libs.versions.toml` 决定 | 多数 Apache-2.0；commons-compress Apache-2.0；JUnit EPL-1.0 等（待生成报告确认） | Maven/Google | 未修改 | 随分发附带第三方许可/NOTICE（视各依赖要求） | 当前无 Gradle 依赖许可证报告 | 拆分后生成依赖许可报告并纳入 NOTICE（核查传递依赖） | P1 |
| 测试/构建工具 | Gradle、NDK、JDK、Android SDK、Bazel/CMake 等 | 构建环境 | 各自许可 | 官方/镜像 | 未修改 | 一般不随 APK 分发；CI/构建脚本注明即可 | 需确认没有把构建工具二进制随资产分发 | 审计 `tools/` 是否打包任何工具二进制 | P2 |

## 3. Alpine openssh 离线包逐包许可（来源：`.PKGINFO`）

| APK | 包名/版本 | 许可标识 |
|---|---|---|
| `bash-5.3.9-r2.apk` | bash 5.3.9-r2 | GPL-3.0-or-later |
| `bash-binsh-5.3.9-r2.apk` | bash-binsh 5.3.9-r2 | GPL-3.0-or-later |
| `busybox-1.38.0-r9.apk` | busybox 1.38.0-r9 | GPL-2.0-only |
| `libcrypto3-3.5.10-r0.apk` | libcrypto3 3.5.10-r0 | Apache-2.0 |
| `libedit-20260512.3.1-r0.apk` | libedit 20260512.3.1-r0 | BSD-3-Clause |
| `libncursesw-6.6_p20261114-r0.apk` | libncursesw 6.6_p20261114-r0 | X11 |
| `musl-1.2.6-r7.apk` | musl 1.2.6-r7 | MIT |
| `ncurses-terminfo-base-6.6_p20261114-r0.apk` | ncurses-terminfo-base 6.6_p20261114-r0 | X11 |
| `openssh-10.6_p2-r0.apk` | openssh 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-client-common-10.6_p2-r0.apk` | openssh-client-common 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-client-default-10.6_p2-r0.apk` | openssh-client-default 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-keygen-10.6_p2-r0.apk` | openssh-keygen 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-server-10.6_p2-r0.apk` | openssh-server 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-server-common-10.6_p2-r0.apk` | openssh-server-common 10.6_p2-r0 | SSH-OpenSSH |
| `openssh-sftp-server-10.6_p2-r0.apk` | openssh-sftp-server 10.6_p2-r0 | SSH-OpenSSH |
| `readline-8.3.3-r1.apk` | readline 8.3.3-r1 | GPL-3.0-or-later |
| `zlib-1.4-r0.apk` | zlib 1.4-r0 | Zlib |

注：Alpine `license` 字段是包声明的 SPDX/自定义标识；`SSH-OpenSSH` 为 OpenSSH 自定义许可，发布时需附完整文本或官方链接喵。

## 4. 需要补齐的许可证文件清单

- 根/各 ST 仓库（拆分后 5 个）：`LICENSE`（Apache-2.0）、`NOTICE`（如有）、`README` 合规说明。
- `third_party/vtfx`：补齐上游 NOTICE（若上游有）、修改说明；保留 `LICENSE` 与 Unicode License V3 文本。
- `third_party/proot`、`third_party/talloc`：随 fork 保留 LICENSE/COPYING；根仓建立 `THIRD_PARTY_NOTICES` 汇总。
- QEMU：`BR-get/qemu` 保留上游 `COPYING`、`COPYING.LIB`、补丁与构建脚本。
- Winlator fork：保留根与子模块 `LICENSE`，新增 `NOTICE`/衍生修改说明/源码获取方式。
- `schlen-assets`：每个 release 附 `MANIFEST.json`、`THIRD_PARTY_NOTICES`、许可证文本目录、源码来源链接；Agent 包内确认 `licenses/` 存在喵。
- Gradle 依赖：生成第三方依赖许可清单并纳入总 NOTICE喵。

## 5. 许可证元数据格式选项（待你决定）

- 方案 A：REUSE + SPDX 头 + `LICENSES/` + `REUSE.toml`（推荐用于长期公开分发，合规机器可校验；工作量大）。
- 方案 B：按仓库/第三方目录放 `LICENSE` + `THIRD_PARTY_NOTICES` + 来源清单（工作量中等，人工维护）。
- 方案 C：先保持本审计表与 `THIRD_PARTY_NOTICES`，拆分完成后再引入 REUSE喵。
