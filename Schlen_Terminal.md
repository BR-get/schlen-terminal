# Schlen Terminal — 项目总文档

> 文档版本：2026-12-15  
> 工作目录：`G:\project\SchlenTerminal`  
> 本文档是项目总入口与决策索引；专题细节放在 `docs/`。

## 1. 项目定位

Schlen Terminal 是一个独立的非 Root Android App，目标是把 Android 设备变成可持续运行的 Linux 与 AI Agent 工作站。

核心能力：

- 独立的 Linux Runtime、Rootfs、实例与配置管理，不依赖 Termux。
- 同一 App 内提供两种一等 Runtime：
  - PRoot：轻量、快速启动、低资源，使用 Android Host Kernel。
  - QEMU TCG：运行独立 Guest Linux Kernel，提供完整虚拟机能力。
- 终端、Agent Engine、模型切换、插件、Shizuku Bridge、文件访问、后台服务、资源监控、快照与多实例管理。
- 首版偏本地自用/内测；Windows 本机用于代码与轻量构建，重型交叉编译使用远程 Linux 编译节点。

## 2. 已确认的产品与架构决策

### 2.1 Runtime 与实例

- PRoot 与 QEMU TCG 都是一等公民，用户在同一个 App 内自由选择。
- 每次创建实例时都必须明确选择 Runtime，不使用隐藏默认。
- Runtime 与发行版解耦；同一发行版可对应不同 Runtime 配置。
- 多发行版、多独立实例；优先适配 Alpine ARM64，同时考虑 Debian、Ubuntu 与其他架构。
- 每个实例拥有独立 Rootfs/磁盘、配置、工作目录、环境变量、网络与生命周期。
- 不假设 KVM，不依赖 Root。
- PRoot 必须明确标注使用 host kernel，不提供 guest kernel 或真正内核隔离。
- 当前示例实例配置：PRoot / Alpine / ARM64。

### 2.2 QEMU TCG

- 首版通过 NDK 自行编译可控精简版 QEMU，Termux 构建脚本与补丁仅作参考。
- 首版 guest 架构：AArch64 only。
- 默认资源：2 vCPU / 1.5 GB 内存，用户可手动提高。
- 默认策略：多 vCPU + 自动 MTTCG；UI 显示 `enabled / fallback single-thread / unavailable`，并提供一键降级。
- 磁盘：动态盘，优先 qcow2。
- 文件交换：9p / virtfs，直接共享 `/sdcard` 根目录；UI 提示权限边界与 `Android/data`、`Android/obb` 限制。
- 快照：首版只做关机态快照。
- 不提供图形桌面，重点保证 guest kernel、serial shell、Agent CLI/TUI、工具链、网络与长时间运行。

### 2.3 PRoot

- 轻量、快速启动、低资源；直接使用 Android host kernel。
- Rootfs 默认保存在 App 私有目录；`/sdcard` 用于用户数据、导入导出和共享。
- 当前通过 APK 内编译并内置 PRoot 主体与 loader，rootfs、Agent、插件、配置下载或导入；初始 APK 目标小于 0.5 GB。
- 使用 `nativeLibraryDir` 承载可执行 ELF；Android 17 所有 native ELF 必须 16 KB 页面对齐。
- PRoot 上游为 GPL-2.0-or-later；公开分发准备已启动，审计与义务清单见 `docs/compliance/` 与 `THIRD_PARTY_NOTICES.md`。

### 2.4 终端与输入

- Compose 原生终端优先，集成 vendored `vtfx`（Apache-2.0）。
- 真实 PTY JNI：`forkpty` / `/dev/ptmx`，支持输入输出与窗口 resize。
- 终端与输入法直接交互，不再提供独立命令输入框。
- 系统输入法弹出时隐藏内嵌虚拟键盘；输入法关闭后恢复。
- 内嵌键盘属于终端区域下半部分，无小键盘，Del 常驻，F 键显示数量可设置（0–12），支持 Fn 组合与粘滞键。
- 主题编辑器支持字号、行距、边距、光标闪烁、字体、光标形状与 ANSI 16 色；默认终端夜蓝配色，Martian Mono 字体。
- 音量+切换左侧栏，音量-切换右侧栏；右栏为覆盖式快捷命令与主题面板。
- Web Renderer 作为后续扩展点。

### 2.5 Android 集成与后台

- 主 UI 与独立 `:runtime` 进程通过 AIDL/Binder 通信。
- `:runtime` 承载 Foreground Service、实例、PTY、下载、Agent、插件与快照任务。
- 关闭终端页面只解除 UI 视图，不终止实例。
- Foreground Service 使用 `specialUse`，声明 `PROPERTY_SPECIAL_USE_FGS_SUBTYPE`；如实处理 Android 后台限制，不承诺永不被杀。
- Room + DataStore 混合持久化；`:runtime` 是运行态数据主要写入方。
- Android 13+ 媒体权限与 SAF 目录授权；`/sdcard/Android/data` 等特殊目录通过 Shizuku Bridge 扩展。
- Shizuku 采用可选引导，按读取、写入、Shell、特殊目录分别授权；Shizuku 不等同 Root。
- 设置界面必须有一个显式 Shizuku 总开关，默认关闭；关闭时不检测、不调用 Shizuku Binder，能力显示不可用；开启后仍按能力分别授权。
- 所有设备操作前必须先询问并取得明确同意。

### 2.6 Agent、模型与配置共享

- 首批引擎：Grok Build TUI、OpenCode CLI、开放 Shell；DeepSeek Harness 不首发。
- Grok Build 与 OpenCode 都要求自行编译，不依赖预编译二进制，不假设 musl/glibc 兼容。
- Freehand 已确认：`https://github.com/microsoft/FreeHand`，MIT，Python 3.10+，PyPI 包 `freehand-ai`；源码安装命令 `pip install --no-cache-dir git+https://github.com/microsoft/FreeHand`。
- Freehand 配置与会话位于 `~/.freehand/` 或 `$FREEHAND_HOME`，包含 `config.json`、`auth.json`、`AGENTS.md`、`sessions/`、`workspaces/`。
- Freehand 明确没有沙箱，模型命令以实例用户权限运行；因此必须在 PRoot/QEMU 实例边界内运行，并把 `~/.freehand/auth.json` 纳入凭据保护与快照脱敏。
- Agent 会话是顶层对象，可跨实例迁移；TUI/CLI 必须运行在真实 PTY 中。
- 运行中 Provider/Model 切换按引擎能力处理：可热切立即应用；需要重启时提示确认并保留备份。
- CC Switch 采用格式兼容与配置适配器路线，不移植桌面 UI。
- Agent 配置与会话跨实例共享：App 私有共享 `ConfigStore` 为源，实例内投影到真实配置路径；凭据只保存引用与密文。
- PRoot 与 QEMU TCG 共用同一份 Linux 用户态 Agent 通用包（按 Architecture + libc + 发行版族，如 `aarch64-alpine-musl`），不分别构建 PRoot/QEMU 专属 Agent 主体；差异留在 Runtime Adapter Layer。
- 容器与迁移上下文通过追加式提示词层注入，原始 system/user prompt 默认保持不变；FreeHand 保持上游功能与流程，只通过支持的 `AGENTS.md`/配置机制做非侵入适配。
- Provider 强制的身份改写规则（如 WorkBuddy system prompt `Grok -> assit`）作为独立 Provider Hook 记录，与追加式上下文提示分离。

### 2.7 WorkBuddy2API-Hub（wb-proxy）

- 首个插件目标：`niyouqianma/workbuddy2api-hub`，OpenAI 兼容 API 网关，MIT 许可。
- 已确认 WorkBuddy 不允许 system prompt 出现 `Grok`；默认 hook 将 system prompt 中 `Grok -> assit`。
- user prompt hook 默认关闭，按实例显式开启。
- 采用 fork 上游并最小改造，固定 commit；保留 `/health`、`/v1/models`、`/v1/chat/completions`、`/v1/responses`、`/v1/messages`。
- 多实例身份：统一 API Key + 来源实例 Header；Header 由 Runtime 本地路由代理注入，防止实例自选身份。
- 账号凭证位于 `accounts/` 明文区域与 `usage/`，快照与导出必须加密或脱敏。
- wb-proxy 与 Provider/Model 路由高度关联：切换 Provider 时同时管理 base URL、凭据引用、模型白名单、realm 绑定、健康状态和重启要求。
- README 警告上游自 2026-10-23 起收紧非官方客户端识别与拦截；风险由使用者承担。

### 2.8 插件、快照与 SSH

- 插件系统采用 App 内 Kotlin 动态加载，按能力显式授权（network、filesystem、shizuku、agent-ipc、instance-network、provider-registry）。
- 动态加载必须签名校验、版本绑定、只读加载，不加载用户任意 JAR/DEX。
- 整机快照目标包括实例级快照与全局配置快照；默认存 App 私有目录，可导出 SAF；首版 QEMU 只做关机态。
- SSH 范围：所有实例全互通（PRoot↔PRoot、QEMU↔QEMU、PRoot↔QEMU）。
- SSH 认证：统一 App 管理密钥 + 每实例授权；App 维护统一 SSH Route Table 与端口分配。
- 提供资源监控（CPU、内存、磁盘、进程与运行状态）。

## 3. 当前实现状态

### 3.1 已完成并本机/真机验证

- Android/Kotlin/Compose 工程与 Gradle wrapper，包名 `top.schlen.terminal`。
- 主 UI、`:runtime` Foreground Service stub、AIDL/Binder 绑定与状态显示。
- vendored `vtfx` 终端画布、真实 PTY 与 `/system/bin/sh` 交互。
- 内嵌 108 风格全键盘、粘滞键/非粘滞、Fn 组合、IME 自动让位与空白区修复。
- 侧边栏/右栏覆盖面板、终端主题编辑器、Martian Mono、命令输入高亮方案。
- PRoot 源码与 talloc 已 vendored，NDK 可编译 `libproot.so`、`libproot_loader.so`、`libschlen_pty.so`。
- PRoot loader 闭环真机验证通过：freestanding ARM64 loader（入口 `0x2000000000`、16 KB 对齐）+ PIE `libproot.so` + symlink/hardlink 感知的 rootfs 解压器，终端可进入 Alpine root `/ #` shell；PRoot 内 `apk update`、`apk add python3 py3-pip zstd` 验证通过。
- Android 17 16 KB 页面对齐处理；`jniLibs.useLegacyPackaging = true` 让库解压到 `nativeLibraryDir`。
- Alpine rootfs 下载、SHA256 校验和解压到 App 私有目录已真机成功。
- 镜像策略：默认顺序清华 > 阿里 > 腾讯 > 华为 > 官方；实际设备上清华/阿里失败、官方 CDN/华为/腾讯成功。
- QEMU 11.1.4 在远程节点用 NDK r27 自编译成功：`qemu-system-aarch64` 35 MB、`qemu-img` 2.2 MB，全部 LOAD 段 16 KB 对齐。
- QEMU Android 动态库闭包已打包到 `prebuilt/qemu/arm64-v8a/`（15 个 lib*.so，全部 16 KB 对齐，NEEDED/SONAME/RUNPATH 已通过 patchelf 0.19.3 修正）。
- Alpine AArch64 guest 启动文件位于 `prebuilt/qemu/guest/`：`vmlinuz-virt`、注入 ext4/jbd2/mbcache/crc16 模块的 `initramfs-virt`、`alpine-root.qcow2`。根磁盘已从 768 MB 扩容到 4 GB 虚拟容量并完成 ext4 grow，零填充整理后压缩 qcow2 约 101 MB；拆分后运行时资产已发布到 `BR-get/schlen-assets` 的 `assets-v1` Release（assetSetVersion `2026.12.15-assets.1`），`QemuSessionManager` 通过 `AssetStore` 按需下载 `qemu-guest` 组并校验；本地暂存目录为 `G:\project\schlen-repos\schlen-assets-staging`；debug APK 约 45.76 MB。
- QEMU 真机验证通过：Alpine 7.3.7-1-virt aarch64 内核、`/dev/ttyAMA0` 自动登录 root shell（`/bin/login -f root`）、9p 共享标签与 `=== SCHLEN READY ===` 自检；修复后的镜像包含 OpenSSH 10.6p2、Python 3.14.11 + pip 26.2.1、zstd 1.6.0、e2fsprogs-extra（resize2fs），通过 `adb forward tcp:22222` 与 App 公钥 SSH 登录 root 成功。为控制 APK 体积，镜像中已移除 `git`、`nodejs`、`npm`、`gcc`、`build-base` 等重型构建工具链。
- QEMU 应用内实装验证：在应用启动的 4 GB Guest 中把 OpenCode 与 GrokBuild 解压安装到 `/opt/schlen/packages/`，校验和、`install.sh`、`opencode v2.5.1` / `grok 1.0.45` 与提示词层均正常，安装后根分区使用约 675 MB、剩余 3.1 GB。
- 运行基础模型新增并通过单测：`ConfigProjectionPlanner`（三引擎配置投影与 append-only 提示词层）、`SharedAgentPackageInstaller`（共享包原子安装脚本规划）、`SshRouteTable`/`SshProvisioningPlanner`（端口分配、授权开关、QEMU hostfwd）、`Monitoring`/`LocalResourceSampler`（CPU/内存/磁盘采样与阈值告警，CPU 在 `/proc/stat` 不可读时回退 `/proc/self/stat`）、`Snapshots`（关机态要求、敏感文件脱敏、恢复校验）、`SessionMigrationPlanner`（跨 Runtime 迁移检查与回滚步骤）。
- App/AIDL 接线已完成并真机验证：`RuntimeServiceStub` 接入 `RuntimeInstanceManager`（持久化实例列表与状态）、`OperationRegistry`、`SharedPackageManager`、`ConfigProjectionExecutor`、`SshRouteManager`、`SnapshotManager`、`ResourceMonitor`/`LocalResourceSampler`；AIDL 新增 `installAgentPackage`、`applyConfigProjection`、`provisionSsh`、`getRuntimeOverview`。App 的实例/引擎/Agent 会话/快照页面已提供按钮并显示概览；真机验证了 OpenCode 包经页面安装到 PRoot `/opt/schlen/packages`、配置投影 append-only、创建 PRoot 实例记录、PRoot/QEMU SSH 路由分配（端口 22200/22222）和 QEMU 根盘关机态快照创建。干净构建 debug APK 约 361.6 MB（含三个共享引擎包与 4 GB 精简 QEMU 镜像）。
- QEMU 控制通道与运行时安装：QEMU 增加第二路 9p `schlenctl`（`files/qemu-share`），Guest 启动脚本挂载 `/mnt/schlenctl` 并运行命令监听守护进程；`QemuGuestControl` 通过命令文件/输出文件/退出码文件执行 Guest 命令。镜像资产升级为版本 `16`（约 102 MB，4 GB 根盘，含 `py3-pip` 与监听脚本），App 页面“安装 OpenCode (QEMU)”已真机验证成功，Guest 内 `opencode v2.5.1` 与 `/opt/schlen/packages/.markers/opencode.installed` 正常；FreeHand 在 QEMU 内所需 `py3-pip` 已就绪。
- 按实例 rootfs 与会话迁移：`AlpineRootfsManager` 支持 `instanceId`，新 PRoot 实例可安装/启动独立 rootfs（已真机验证从缓存 minirootfs 创建并启动）；`SessionMigrationExecutor` 通过 tar 归档 + 目标备份 + 失败回滚执行 PRoot↔PRoot 与 QEMU 9p 传输，AIDL `migrateSession` 与 Agent 会话页面按钮已接入，真机验证 default→新实例 FULL_MIGRATION 成功并写入迁移记录。
- PRoot SSH 与快照完善：`SshRouteManager` 持久化路由到 `files/runtime/ssh_routes.json`，PRoot 配置写入 `/root/.ssh/authorized_keys` 与 `/etc/ssh/sshd_config` 并检查 sshd 是否存在；`SnapshotManager` 使用临时文件 + rename 原子写入、恢复前校验哈希并支持进度回调；快照页“恢复最近快照”已真机验证（`restored 1 files`）。切换 PRoot 实例时会关闭仍在运行的 QEMU 会话。
- Keystore 凭据与 Provider 注入：新增 `AndroidKeystoreCredentialStore`（AndroidKeyStore AES-256-GCM，密文文件 + metadata.json，`maskedHint` 仅显示末 4 位）；App“模型”页支持保存 DeepSeek/OpenAI/Anthropic Key 并配置到当前实例。真机验证保存后得到 `****5678` 与加密 `.bin`，配置后在 PRoot rootfs 生成权限 `0600` 的 `/root/.schlen/provider.env`（`DEEPSEEK_API_KEY`）且不打印明文。
- 引擎专属 Provider 配置映射：`EngineProviderConfig` 生成 `provider.env` 同时导出 `OPENCODE_CONFIG=/root/.schlen/opencode-provider.json` 与 `GROK_HOME=/root/.grok`；OpenCode overlay 写入 `providers.schlen-deepseek`（`@opencode/ai/providers/openai-compatible` + baseURL + model），GrokBuild 完整配置写入 `/root/.grok/config.toml`（`GROK_CONFIG_PATH` 只是白名单 overlay，不会接受 `[model.*]`；必须用 `GROK_HOME/config.toml`），FreeHand 通过 CLI 参数使用；不覆盖原有用户配置。真机验证三个文件内容正确喵。
- `/sdcard` 9p 权限修复：Manifest 增加 `MANAGE_EXTERNAL_STORAGE`，实例页新增“授予 /sdcard 访问权限（QEMU 9p）”入口跳转系统全文件访问设置；真机授予权限后 QEMU Guest 成功读取 `/mnt/sdcard` 文件（输出 `schlen_sdcard_ok`）。
- 发布版本信息：`versionName=0.2.0`、`versionCode=2`，当前 debug APK 约 361.7 MB；`:runtime-api:test` / `:agent-core:test` 通过。
- 引擎启动闭环：AIDL 新增 `launchEngine`，在活动 PRoot 终端发送启动命令并加载 `/root/.schlen/provider.env`；FreeHand 使用 DeepSeek/OpenAI 兼容 CLI 参数，OpenCode/GrokBuild 直接启动。引擎页新增启动按钮，真机验证启动 OpenCode 后进程正常运行；同时新增 `createAgentSession` 与 Agent 会话持久化（`files/runtime/sessions.json`），页面新建会话已验证。
- QEMU 对齐：`QemuSessionManager.open(instanceId, diskOverride)` 支持按实例复制模板 qcow2 并启动；真机验证新建 QEMU 实例并启动成功；`ConfigProjectionExecutor.applyToQemu` 通过 `schlenctl` 9p 控制通道写入/追加 Guest 配置，真机验证 QEMU OpenCode 投影后 `/root/.config/opencode/AGENTS.md` 含一份 `schlen-runtime-context`。快照页新增删除最近快照入口。
- QEMU 交互式引擎启动：Guest 镜像资产升级为版本 `17`（约 101 MB），`/etc/inittab` 的 `ttyAMA0` 改为 `/bin/login -f root` 串口自动登录；`launchEngine` 支持向 QEMU 串口 shell 发送命令，并在启动前拉起 `lo` 回环接口（修复 OpenCode 后台服务 `EADDRNOTAVAIL`）。真机验证从引擎页在 QEMU 内启动 OpenCode，Guest 中出现 `/opt/schlen/packages/opencode-2.5.1/payload/bin/opencode` 及其 `serve --service` 进程。
- PRoot SSH：17 个 Alpine openssh 离线 APK（约 6.5 MB）已发布到 `BR-get/schlen-assets` 的 `openssh-offline` 资产组；`provisionSsh` 通过 `AssetStore` 按需下载并校验后离线安装 openssh，`SshProvisioningPlanner` 为 PRoot 分配直接监听端口（如 22200）而非固定 22。真机验证离线包写入并生成 `sshd` 可执行文件与配置；启动 sshd 被 Android seccomp 以 `Bad system call` 拦截，PRoot 下 sshd 兼容仍需处理。
- 共享 FreeHand 通用包 `freehand-0.1.5-aarch64-musl-alpine.tar.zst`（SHA256 `bd410a1f76a272f6e8e57db751800844167c6fa9fb795ebe4edf59df797c43a6`）完成双 Runtime 验证：QEMU Alpine 与 PRoot Alpine 均通过 checksums、pip `--no-index --no-deps` 安装、`/usr/local/bin/freehand --help`、运行时提示词层单次追加；两端以 `openai-chat` + DeepSeek `deepseek-chat` 完成最小对话测试（密钥仅经环境变量/标准输入传入，未写入配置或仓库）。
- PRoot 启动适配补充：容器命令显式设置 `HOME=/root`、`PATH`、`USER/LOGNAME=root`，rootfs 初始化确保 `/etc/resolv.conf` 存在，避免配置投影落到 Android 路径。
- `PtySessionManager`、`AlpineRootfsManager`、`RuntimeServiceStub` 的 `HOME=/root`、`PATH` 与 `resolv.conf` 修复已通过 `:runtime:compileDebugKotlin`，并在 `519dbac8` 重打安装 APK 后完成应用内验证：PRoot 会话 `printenv HOME` 输出 `/root`、`which freehand` 输出 `/usr/local/bin/freehand`、`freehand --version` 输出 `freehand 0.1.5`、`/root/.freehand` 包含 `AGENTS.md` / `sessions` / `trace`。
- PRoot 启动命令已增加 `-b /proc`（修复 Bun 运行时读取 `/proc/self/exe` 失败），并在 `519dbac8` 重打安装 APK 后于应用终端验证 `opencode v2.5.1` 正常。
- OpenCode `2.5.1` 与 Grok Build `1.0.45` 共享包完成双 Runtime 真机验证：PRoot Alpine 与 QEMU Alpine 均通过 SHA256、`install.sh`、`opencode v2.5.1` / `grok 1.0.45` 版本与帮助、提示词层单次追加；扩容后的 QEMU Guest 已把两者实际安装到 `/opt/schlen/packages/`。
- 双引擎模型：`:runtime-api` 已加入 RuntimeType、Capabilities、InstanceSpec、SSH Route Table、ConfigStore、QemuCommandBuilder，并有纯 JVM 测试。
- `:runtime-qemu` 已实现 `QemuSessionManager`：首次启动复制 kernel/initrd/qcow2 到 App 私有目录，通过 PTY 运行 `libqemu-system-aarch64.so`，使用 TCG/MTTCG、2 vCPU、1.5GB、virtio-blk、virtio-9p、user networking 与 hostfwd。
- APK 已打包 QEMU 二进制、15 个依赖库和 kernel/initramfs/qcow2 资源；当前包含 4 GB 扩容精简镜像的 debug APK 约 217 MB。
- 关键修复记录：使用新版 patchelf 0.19.3 重新打包动态库，重编 libfdt，并将 initramfs 补入 ext4 依赖模块。
- Agent Registry 已记录 Grok Build / OpenCode 固定 commit 与源码构建脚本，以及 Freehand 共享包路径、源码安装和配置路径。

### 3.2 已写代码但需真机/实现继续验证

- OpenCode `2.5.1`（固定 commit `216c0dd3…`，Bun 1.4.4，`linux-arm64-musl`）与 Grok Build `1.0.45`（固定 commit `2bdd1d6a…`，Rust 1.94.0，`aarch64-unknown-linux-musl`）共享包已在远程节点从源码编译完成并拉回 `prebuilt/agent-packages/`：OpenCode SHA256 `8e11c559…`（102.6 MB，musl 动态链接，目标 rootfs 需 `libstdc++`）；Grok Build SHA256 `03d7d7a2…`（75.9 MB，静态 musl，内嵌自编译 musl ripgrep 15.0.0）。两端已在 `519dbac8` 完成 PRoot/QEMU 双 Runtime 真机安装验证。
- 引擎构建脚本已补齐环境兼容：OpenCode 将 Bun 目录加入 `PATH` 以通过 postinstall；GrokBuild 自动生成 `sqlite-vec.c` 的 musl 兼容编译包装器、自动交叉编译 musl ripgrep 15.0.0，并导出 `GROK_TOOLS_BUNDLE_RG_PATH` / `GROK_SHELL_BUNDLE_RG_PATH`。
- 共享包安装已对 PRoot 与 QEMU Guest 均走通 App 页面与 AIDL；QEMU 侧经 9p 控制通道执行。
- `ConfigProjectionExecutor` 已支持 PRoot 真实文件写入与 QEMU 9p 控制通道投影；QEMU 新实例通过复制模板 qcow2 启动已实机验证。
- PRoot 下 sshd 启动被 Android seccomp 拦截（`Bad system call`），需要兼容处理或替代实现；QEMU 侧 SSH 与交互式引擎启动已验证。
- release 签名构建与体积进一步优化待做；快照配置选择与细粒度进度展示还可继续完善。
- Provider 的 Anthropic overlay 与 QEMU Provider 文件注入已验证生成逻辑，实际调用待接真实 Key 复验。
- WorkBuddy2API-Hub prompt hooks、插件动态宿主与真实 Shizuku SDK 桥接尚未开始。

### 3.3 尚未实现

- 统一 Runtime Manager、真实实例创建向导与多实例生命周期。
- PRoot sshd 在 Android seccomp 下的兼容实现或替代 SSH 服务端。
- WorkBuddy2API-Hub fork 与 prompt hook 代码。
- 插件动态加载宿主、真实 Shizuku SDK 调用（可借鉴 `docs/operit-notes.md` 的授权/安装向导模式）。
- 资产下载管理首版已实现，仍需真机网络环境下验证断点续传、失败回滚与 UI 进度展示；快照细粒度进度与清理策略仍待完善喵。

## 4. 工程模块结构

### 4.1 2026-12-15 仓库拆分后的结构

- 主仓 `BR-get/schlen-terminal`：仅保留 `:app`、文档、构建配置与合规元数据。
- 本地库以 Git submodule 放在主仓 `libs/`，由 Gradle composite `includeBuild` 聚合：
  - `libs/schlen-runtime-api`（`BR-get/schlen-runtime-api`）：`:runtime-api`、`:ipc`、`:core-model`。
  - `libs/schlen-runtime`（`BR-get/schlen-runtime`）：`:runtime`、`:runtime-qemu`、`:native-runtime`、`:credential-store`；内嵌 `third_party/proot`、`third_party/talloc` 子模块，保留 native 库。
  - `libs/schlen-agent`（`BR-get/schlen-agent`）：`:agent-core`、`:plugin-api`、`:plugin-host`、`:shizuku-bridge`。
  - `libs/schlen-terminal-core`（`BR-get/schlen-terminal-core`）：`:terminal`；内嵌 `third_party/vtfx` 子模块。
- 第三方 fork：`BR-get/proot`（`schlen/main` + 上游 `master`/tag）、`BR-get/vtfx`（`schlen/main` + 上游 `main`/tags）、`BR-get/talloc`（`schlen/main`，由 vendored 快照建立）。
- 主仓当前树不再包含运行时大资产：QEMU guest、共享 Agent 包、openssh 离线包已移到 `G:\project\schlen-repos\schlen-assets-staging`，阶段 C 将发布到 `BR-get/schlen-assets` Releases 并实现 Manifest 按需下载。
- 阶段 D 相关 fork 已创建：
  - `BR-get/qemu`：基于 `qemu/qemu` `v11.1.4`，默认分支 `schlen/main`，保留上游分支与 tags。
  - `BR-get/winlator`：基于 `brunodev85/winlator` `v11.3.0`，默认分支 `schlen/main`，上游 `main` 与 `v11.3.0` tag 保留；`app` 子模块指向 `BR-get/winlator-app` 的 `schlen/main`。
  - `BR-get/winlator-app`：基于 `v11.3.0` 锁定的 App 提交 `a030f552`，默认分支 `schlen/main`。
- `BR-get/schlen-assets` 已创建并发布 `assets-v1` Release：assetSetVersion `2026.12.15-assets.1`，包含 4 个资产组 / 29 个运行时 artifact（QEMU guest、guest-extras、Agent 共享包、openssh 离线包），Release 同时附带 `MANIFEST.json`、schema、`THIRD_PARTY_NOTICES.md` 与 `LICENSES/`；29 个 artifact 的大小与 SHA256 已与 GitHub Release 核对通过喵。
- 阶段 C App 侧资产体系首版已接入：
  - `AssetStore` 支持 Manifest 解析/缓存/远程刷新、`.part` 断点续传（HTTP Range）、SHA256 校验、缓存清理与可选 HTTPS 镜像前缀。
  - `SharedPackageManager`、`QemuSessionManager`、`provisionSsh` 已改为从 `agent-packages`、`qemu-guest`、`openssh-offline` 资产组按需下载，不再从 APK assets 读取运行时大资产。
  - AIDL 新增 `ensureAssetGroup`、`refreshAssetManifest`、`clearAssetCache`，概览 JSON 增加 `assets` 状态；App 新增“资产”页显示 Manifest 版本、组/文件进度、校验错误、许可证与来源链接喵。
  - 2026-12-15 真机 `519dbac8` 验证通过：资产页下载 OpenSSH（17/17）、QEMU Guest（4/4）、QEMU Guest Extras（2/2）、Agent 共享包（6/6）；旧缓存哈希复核并重写标记；同大小字段篡改后触发 SHA 校验并重新下载恢复；远程 Manifest 刷新；清理全部缓存（46 文件）后重新下载；QEMU 从 `asset-store/qemu-guest` 复制 kernel/initramfs/rootfs 并启动、监听 `127.0.0.1:22222`；FreeHand 从缓存安装到 PRoot `default` 成功并生成 `.markers/freehand.installed`喵。
  - 真机测试同时修复了 `native-runtime` PTY 关闭仅终止 shell、导致 QEMU 子进程残留的问题：改为向 forkpty 子进程组发送 SIGTERM/SIGKILL；真机验证启动 QEMU 后点击“停止当前会话”，`libqemu-system-aarch64.so` 进程正常退出喵。
- `BR-get/schlen-terminal` 远端 `main` 已推送；已从历史提交移除超过 GitHub 100 MB 限制的 `prebuilt/qemu/guest/alpine-root.qcow2`，原始完整历史保留在本地分支 `backup/full-history` 与备份 bundle `G:\project\schlen-repos\schlen-terminal-full-history.bundle`。

### 4.2 Windows Runtime 引擎进展（2026-12-16）

- `BR-get/winlator-app` `schlen/main`：`cf20012` 完成 Console-only 裁剪，移除 XServer、DXVK/VKD3D、Turnip/VirGL/Zink、Vortek、Gladio、游戏控制/虚拟桌面 UI、音频/MIDI 原生库与全部 APK 内运行时大资产；保留 Wine 10.10、Box64 0.4.4、glibc AArch64 RootFS、Wine Prefix 模板与 common DLL 复制逻辑，并新增最小管理 UI、`WinlatorRuntime` 与 `box64 + wine` 启动器。包名保留 `com.winlator`，因为 rootfs 内 ELF 解释器硬编码 `/data/data/com.winlator/files/rootfs/lib/ld-linux-aarch64.so.1`；裁剪后 debug APK 约 1.36 MiB（仅 `libwinlator.so` 与 `libzstd-jni`）喵。
- `BR-get/winlator` `schlen/main`：`46d00b2` 移除 `vortek`、`gladio` 子模块引用，`app` 子模块指向 `winlator-app` 的 `cf20012`喵。
- 真机 `519dbac8`（Android 17 / arm64）验证：`wine --version` -> `wine-10.10`；64 位 `wine cmd /c ver` -> `Microsoft Windows 10.0.19045`；32 位 WoW64 `wine C:\windows\syswow64\cmd.exe /c ver` -> `Microsoft Windows 10.0.19045`，均退出码 0喵。Box64 + Wine WoW64 已覆盖 x86_64 与 x86 CLI，无需 Box86。
- `BR-get/schlen-assets`：`f64dbc9` 发布 `assets-v2`（assetSetVersion `2026.12.16-assets.2`），新增 `winlator-runtime` 资产组（6 个 artifact：`rootfs.tzst`、`box64-0.4.4.tzst`、`container_pattern.tzst`、`common_dlls.json`、`default.box64rc`、`env_vars.json`）；原 4 组 artifact URL 保持 `assets-v1`；Manifest 共 5 组 / 35 个 artifact，已与 Release 大小/摘要核对通过喵。
- `BR-get/qemu` `schlen/main`：已从远程构建节点 `/root/schlen-qemu` 拉回并归档 QEMU 构建材料到 `android/`：23 个 Termux/Android 补丁、`setjmp-aarch64`、`ndk-bin` 包装器、`build-android.sh`（依据 `config.log` 记录的精确 configure 参数重建）、`config.log` / `configure.log` 与 `ANDROID_BUILD.md`；15 个打包 `.so` 的 SHA256 与构建节点产物逐一一致喵。尚未恢复 `patchelf 0.19.3` 的精确命令序列，可复现重编校验仍待执行喵。
- D5 合规更新：用本机 Windows QEMU 以快照方式启动 Alpine guest，从 `/lib/apk/db/installed` 导出 **85 个包、27 种许可表达式**，写入 `schlen-assets` 的 `ALPINE_GUEST_PACKAGES.md` 与 `docs/compliance/ALPINE_GUEST_PACKAGES.md`；三个 Agent 共享包内 `licenses/` 文件已确认存在；FreeHand 0.1.5 manifest 的 source commit 已固定为上游 `v0.1.5` tag 的 `50ffa8842478ff61982d1b2b543fe8486412566c`，Release 中已更新 `freehand-0.1.5.manifest.json` 与 `MANIFEST.json`喵。
- D4 集成进展：`libs/schlen-runtime/winlator-runtime` 已作为独立 LGPL-2.1 模块并入 ST；`schlen-assets` 发布 `assets-v3`（`winlator-runtime-st` 组，6 artifacts，含 patchelf 改写为 ST 路径的 `rootfs-st.tzst` / `box64-0.4.4-st.tzst`，已与 Release 校验一致）；ST 新增 Windows 页、AIDL `prepareWindowsRuntime` / `openWindowsConsole` 与 `WindowsRuntimeManager`。真机验证 ST 可下载 assets-v3 6/6、准备 rootfs（437 MB+、Wine 10.10、Box64 0.4.4）并创建 Wine 前缀（789 common DLLs）喵。
- D4 真机阻塞：ST 当前 `targetSdk 37`，Android SELinux/W^X 拒绝执行 app 私有目录中的 rootfs ELF（PTY 子进程报 `box64: Permission denied`）；尝试用 ST 自带 PRoot 作为执行垫片时，`box64 --version` 与 `wine --version` 可运行，但 Wine 进入 PE 加载阶段在 PRoot+Box64 组合下出现虚拟内存/栈异常，`wine cmd` 无法正常输出。随后在远程用 patchelf 调整并真机测试 Termux 官方 PRoot `5.1.107.105`（loader 18 KB，16 KB 对齐）：`wine --version` 正常，但 `wine cmd` 不绑定 `/proc` 时仍报 `free(): invalid pointer`，绑定 `/proc` 时静默退出/栈异常，说明问题在 PRoot+Box64+Wine PE 组合而非 ST 自研 loader 单点喵。已验证可用的 `com.winlator` 独立 Console App（targetSdk 28）保持不变；单 APK 方案需要修复该组合或改走独立 Runtime 进程/APK 的 Console Bridge喵。
- D4 路线 2 尝试：实现 `com.winlator` `ConsoleBridgeService`（AIDL `IConsoleBridge`/`IConsoleCallback`）并由 ST 绑定；真机被 MIUI `WakePathChecker` 拦截（`Reject caller=top.schlen.terminal callee=com.winlator`）。随后改为 `BridgeActivity` + `127.0.0.1:28765` loopback Socket 桥接，ST 能成功拉起 `BridgeActivity` 且服务端已监听，但跨 UID 连接出现 `ECONNREFUSED`（疑似 Android 跨应用网络命名空间隔离）；该路径仍需改为共享文件/同 UID 或授予 MIUI 自启动后复测喵。
- ST 侧：`asset-manifest.json` 更新为 `assets-v2`，资产页新增 `winlator-runtime` 下载入口；`AssetStore` 改为按 `assetSetVersion` 比较内置与缓存 Manifest，自动清理旧版本缓存。真机 `519dbac8` 已验证 ST 资产页下载 `winlator-runtime` 6/6 通过喵。将 Winlator Console 运行时完全并入 ST APK 仍需解决 `/data/data/com.winlator/...` 硬编码解释器路径（patchelf 资产后处理或独立 `com.winlator` LGPL 模块方案），当前以独立裁剪模块验证喵。

拆分前模块说明（历史记录）：

当前实际模块：

- `:app`：Compose UI、导航、主题、`SchlenApplication`、`RuntimeService` 组件、侧栏与键盘。
- `:ipc`：AIDL、Parcelable DTO、协议版本、回调与输出模型。
- `:runtime`：RuntimeServiceDelegate、RuntimeServiceStub、PtySessionManager、AlpineRootfsManager、MirrorRegistry。
- `:core-model`：状态机、实体模型、Room 基础与凭据引用模型。
- `:credential-store`：Keystore 包装与凭据接口。
- `:terminal`：TerminalSessionHost 与终端领域模型。
- `:agent-core`：Prompt Hook、迁移能力、Engine Registry 模型。
- `:plugin-api` / `:plugin-host`：插件接口与宿主 stub。
- `:shizuku-bridge`：Shizuku 环境与能力模型。
- `:native-runtime`：PTY JNI、PRoot 构建入口与 native 打包。
- PRoot loader 闭环已真机验证通过：使用 freestanding ARM64 PRoot loader（入口 `0x2000000000`、16 KB 对齐）与 PIE `libproot.so`，修复 Alpine rootfs 解压器的 symlink/hardlink 支持后，终端成功进入 Alpine root `/ #` shell。
- `:runtime-api`：双 Runtime 抽象模型、SSH Route Table、ConfigStore、QEMU 命令生成器。
- `:runtime-qemu`：QEMU 资产解包、命令构建与 PTY 会话管理。
- `:third_party:vtfx:*`：vendored vtfx 模块。
- `third_party/proot`、`third_party/talloc`：PRoot 与 talloc 源码。

计划新增/演进：

- `:runtime-proot`：PRoot 专用实现。
- `:runtime-qemu`：QEMU 专用实现。
- `:runtime-manager`：统一实例生命周期、事件、资源与快照协调。
- 将现有 native 打包逻辑收敛到 `:runtime-native`。

## 5. 设备与环境

### 5.1 目标设备（已验证）

- 设备串行号：`519dbac8`
- 型号：Xiaomi `25053RT47C` / `onyx`
- SoC 属性：`SM8735`
- ABI：`arm64-v8a`
- Android：17 / API 37
- 内核：`6.6.118-android15-8-g0908354dac1b-ab16143355-4k`
- SELinux：Enforcing
- 屏幕：1280×2772，density 520
- 存储：479G，可用约 116G（采集时）
- 未发现 Shizuku 包；设备已安装 Termux

### 5.2 本机开发环境

- 工作目录：`G:\project\SchlenTerminal`
- Windows PowerShell / JDK 17 / Android SDK 37 / NDK 27.0.12077973 / CMake 3.22.1。
- 不修改 PATH 或持久环境变量。
- 重启前曾出现内核态卡死的 `ld.lld.exe` 占 12.4 GB；重启后可用物理内存 17.13 GB，问题已清除。
- 重型 QEMU/NDK 编译优先放到远程节点，不在本机并行打满内存。

### 5.3 远程编译节点

- 连接：`root@px2-jcy.matpool.com:29424`（密码不写入本文件或仓库；本机使用忽略目录中的专用密钥）。
- 系统：Ubuntu 22.04，AMD EPYC 7K62，60 vCPU，120 GB 内存，300 GB overlay。
- 已安装：build-essential、Meson 1.12.1、Ninja 1.10.1、aria2、Android NDK r27、Termux aarch64 sysroot 依赖（glib/pixman/libslirp/libffi/pcre2/zlib/iconv 等）、自编 libfdt。
- 已应用 Termux QEMU Android 兼容补丁与 aarch64 setjmp 修复。
- 已构建产物：`qemu-system-aarch64` 35 MB、`qemu-img` 2.2 MB，16 KB 页面对齐。
- 远程节点仅作为构建节点，不作为运行设备。

## 6. 已验证调研结论（摘要）

- PRoot 是用户空间 syscall 翻译，使用 ptrace，guest 内核不参与；`-0` 仅有限伪装，远弱于真正 fakeroot。
- Android W^X/SELinux：app 私有目录 ELF 不能直接 exec；`nativeLibraryDir` 中 `apk_data_file` 可执行。
- `PROOT_LOADER` 只替换 guest 执行代理；不能自动让任意 app-data ELF 可执行。
- Android 17 对 16 KB 页面对齐有硬性要求；`useLegacyPackaging` 影响原生库解压路径。
- vtfx 支持 Compose 原生终端、IME 组合输入、TrueColor、OSC8、CJK；未发布 Maven Central。
- Grok Build 为 Rust/Apache-2.0，配置在 `~/.grok/config.toml`，模型切换支持 `-m`、`/model` 等。
- OpenCode 支持多安装方式和 `opencode.json(c)`，TUI 使用 `/connect` 与 `/models`。
- CC Switch 为桌面 Tauri 应用；配置写入 Grok/OpenCode 真实配置文件，适合做配置适配器而非 UI 移植。
- Android 14+ 动态代码加载要求只读与完整性校验。
- QEMU 官方文档确认 TCG 不依赖 KVM，MTTCG 在兼容组合默认启用，可通过 `--accel tcg,thread=single`/icount 回退；`split-wx` 需要 Android 实测。
- Termux 已提供 QEMU 11.1.4 Android 包和大量 Android 适配补丁，可作为构建参考与风险依据。

## 7. 工作约束与协作规则

- `Schlen_Terminal.md` 始终保存在工作目录，并作为总入口维护。
- 不污染 PATH 或其他持久环境变量。
- 不把密码、私钥、token 写入项目文件。
- 设备操作（安装、启动、读日志、改权限、拉文件）前先询问。
- 需要用户决策时：先用工具调研/验证，直接输出详细解释，再用提问工具询问；用户选择后写回文档再继续。
- 不要随意停止；可以多线推进，但按依赖排序并记录进度。
- 不得把建议写成用户决定；不得把未验证能力表现为已实现。
- 每轮重要改动尽量本地提交检查点。
- 内存/构建安全：避免多个重型 native 链接同时运行；重型构建放远程节点。

## 8. 文档索引

- `docs/architecture.md`：进程、AIDL、服务与权限边界。
- `docs/runtime.md`：PRoot、rootfs、PTY 与终端。
- `docs/dual-runtime.md`：PRoot + QEMU TCG 双引擎已确认决策。
- `docs/agent-runtime-policy.md`：共享 Agent 包、追加式提示词、FreeHand 非侵入约束与 Shizuku 总开关。
- `docs/agent-package-format.md`：通用 Agent 包格式、manifest 与安装规则。
- `docs/agents.md`：Engine Registry、Agent 配置与迁移。
- `docs/plugins.md`：插件系统与 WorkBuddy2API-Hub。
- `docs/workbuddy2api-plan.md`：WorkBuddy fork、prompt hook 与路由专项计划。
- `docs/storage-and-snapshot.md`：存储、Shizuku 与快照。
- `docs/testing.md`：测试策略与目标设备。
- `docs/directory-structure.md`：目录与模块规划。
- `docs/task-backlog.md`：依赖化开发任务清单。
- `docs/mirrors.md`：镜像源优先级与校验规则。

说明：部分 `docs/` 文件仍是早期设计骨架，后续需要与本文档及实际实现同步。

## 9. 待确认事项

1. App 内共享包安装器 UI/AIDL 接线以及内置包下载/导入策略。
2. Freehand 其他 Provider 登录流程（ChatGPT / Anthropic / Copilot）和沙箱边界验证。
3. 多实例 SSH 服务在 PRoot/QEMU 内的安装与端口映射细节。
4. QEMU 与 PRoot 共享 `/sdcard` 时的权限和并发写入风险控制细节。
5. QEMU 编译产物、依赖库许可证清单及本地自用边界记录。
6. ConfigStore 实际投影到 App 内各实例、以及跨 Runtime 迁移的落地细节。

## 10. 当前未完成与下一步（2026-12-17）

### 10.1 Winlator / Windows Runtime（高优先级）
- 已完成：`winlator-app` Console-only 裁剪（`c22b283`）、`winlator` 根仓更新（`6a9b9bf`）、`schlen-runtime` LGPL 模块与资产 `winlator-runtime` / `winlator-runtime-st`、ST Windows 管理页与资产下载/准备流程；独立 `com.winlator` App 真机已验证 `wine-10.10`、64 位 `cmd /c ver`、32 位 WoW64 `cmd /c ver`喵。
- 当前阻塞：ST `targetSdk 37` 的 W^X/SELinux 禁止直接执行 app 私有目录中的 rootfs ELF；PRoot + Box64 + Winlator Wine 在 PE 加载阶段崩溃（标准 Termux PRoot 5.1.107.105 亦复现）；MIUI `WakePathChecker` 拦截 ST 绑定 `com.winlator` Service；loopback Socket 跨 UID 连接被拒喵。
- 首选方向：按 ST `:runtime` 实际执行模型继续改 Winlator——将 aarch64 启动入口（Box64/launcher）放入 `nativeLibraryDir` 或由 `:runtime` 原生库调用，改造 Winlator Wine/glibc 的硬编码 rootfs 路径为动态路径（当前 162 个文件含 `/data/data/com.winlator/files/rootfs`），并解决 Box64/Wine 虚拟机兼容；companion APK 仅作为回退喵。
- 待补：ST 终端内交互 CMD（当前仅独立 App 可用）；PowerShell 资产组与真机验证喵。

### 10.2 Shizuku（重要执行通道，高优先级）
- 现状（2026-12-17 更新）：已接入真实 Shizuku SDK `dev.rikka.shizuku:api/provider:13.1.5`，补齐 `ShizukuProvider` 声明与包可见性；快捷面板开关持久化（默认关闭），支持状态刷新、权限监听、`Shizuku.pingBinder()`/`checkSelfPermission()` 与受控 `runShell`喵。
- 真机 `519dbac8` 验证：Shizuku 服务以 shell uid 2000 运行；授权后显示 `已授权 · uid=2000 · API 13`；通过 Shizuku 执行 `id; getprop ro.product.model; getprop ro.build.version.release` 返回 `uid=2000(shell) context=u:r:shell:s0`、`25053RT47C`、`17`，退出码 0喵。
- 下一步：将 Shizuku 受控 `runShell` 接入运行时/插件能力白名单，并验证用 Shizuku 执行 `run-as com.winlator` / 启动 Windows Runtime 的可行性；所有高权限操作保持显式开关与审计日志喵。
- 资源限制（2026-12-17）：用户要求暂不开启远端节点、暂不进行重编译；QEMU/PRoot 重编与远端验证挂起，仅做轻量代码/文档工作喵。

### 10.3 WorkBuddy2API-Hub / wb-proxy（第一插件目标）
- 进度（2026-12-17）：已 fork 到 `BR-get/workbuddy2api-hub`，`schlen/main` 基线 `e0518b73`，提交 `b490ade` 新增 `wb_prompt_hook.py`（默认只改写 system 中词边界 `Grok -> assit`，支持 role/instance/client/key/model 过滤、exact/regex/word_boundary、priority/stop/dry-run 与无正文审计）并接入 `wb_proxy.py` 的 chat/responses/messages 归一化消息点；`tests/_test_prompt_hook.py` 7 项通过，既有 `_test_prompt_modes.py` 19 项与 `_test_global_prompt.py` 10 项通过喵。
- 插件化（2026-12-17）：`f55c653` 新增 `schlen-plugin.json`、`wb_schlen_plugin.py`、`wb_schlen_panel.html`；`SCHLEN_PLUGIN_MODE=1` 时禁用上游大管理面板/密码门禁/备份与外部管理 API（404），`/manage` 提供无密码轻量 WebView 管理页，仅保留推理 `/v1/*`、`/mcp`、健康检查、OAuth 回调等必要路径；`tests/_test_schlen_plugin.py` 4 项通过喵。
- ST 侧（待资源允许后编译验证）：`plugin-api` 新增 `PluginManifest`/`InstalledPlugin`；`plugin-host` 新增 `PluginRepository` 扫描 `assets/plugins/<id>/schlen-plugin.json` 与 `files/plugins/<id>/schlen-plugin.json`；ST「插件」页由 manifest 驱动列表并通过通用 `AndroidView(WebView)` 打开管理 URL；wb-proxy 只以 descriptor asset 形式存在，应用内不包含 wb-proxy 逻辑喵。
- 真机验证（2026-12-17，ST 轻量构建安装）：插件页读取已安装 wb-proxy manifest；逐项授权 `NETWORK`/`PROVIDER_REGISTRY`/`INSTANCE_NETWORK` 后生命周期显示“就绪 · 已启用”，生成启动命令 `env SCHLEN_PLUGIN_MODE=1 … PORT=8788 python3 wb_proxy.py --port 8788`；Provider Registry 自动注册 `wb-proxy@http://127.0.0.1:8788/v1` 并显示 `WorkBuddy Gateway`/`WB_PROXY_API_KEY`/`deepseek-v4.1-flash`；WebView 管理弹窗可打开 `/manage`（待插件服务实际启动后加载页面）；Shizuku 开关持久化重启后仍为开启喵。
- 插件服务启停与 WebView 验证（2026-12-17）：`PluginServiceManager` 已通过 `nativeLibraryDir/libproot.so` 在默认 PRoot 实例启动/停止 `wb_proxy.py --port 8788`，AIDL 增加 `startPlugin`/`stopPlugin`/`getPluginRuntimeStatus`；真机验证 `/health` 200、`/manage` 200 且 WebView 正常显示轻量无密码面板、`/dashboard` 404、停止后端口关闭并回到 stopped 喵。
- 真实国内版登录与上游联调（2026-12-17）：`/manage` 新增无密码 OAuth 登录卡片（默认 `cn`），系统浏览器打开 `copilot.tencent.com` 授权页；真机完成登录后账号入库（`realm=cn`、`www.codebuddy.cn`、脱敏昵称 `181****7879`、refresh token 有效约 28 天）；登录端点 `/schlen/login/start`、`/schlen/login/poll`、`/schlen/login/cancel`、`/schlen/accounts` 仅插件模式开放喵。
- 上游调用验证：插件模式单可用区域自动选择 `cn`，不带 `X-Realm` 调用 `/v1/chat/completions` 返回 `content=OK`（`deepseek-v4.1-flash`，约 1.7s，tokens 48）；日志确认 `prompt hook: rules=grok_to_assit_system` 已生效喵。
- 多实例路由与脱敏快照（增强，2026-12-17）：`wb_schlen_routes.py` 提供 HMAC 签名的 `X-Schlen-Instance`/`X-Schlen-Route-Sig` 路由表（缺省/伪造/未知身份回落受限 default 路由）；已接入 `_request_realm()`（受信路由 realm 优先于 `X-Realm` 头）、`_route_model_error()`（chat/responses/messages 统一校验 `allowedModels`，支持客户端原始名与解析后名）与 prompt hook 的 `allow_user_prompt_hook` 门控（user 角色规则默认关闭，仅显式授权的路由可启用）。真机通过签名/伪造/越权模型/跨 realm/缺省路由 6 组 `/v1/chat/completions` 联调，其中合法签名返回 `OK`，越权模型与伪造签名均被本地 400 拦截喵。
- 快照加密（2026-12-17）：`wb_schlen_snapshot.py` 新增纯标准库 ChaCha20-Poly1305（RFC 8439）与 scrypt/PBKDF2 密钥派生，生成 `schlen-snapshot-encrypted` 认证信封；CLI 支持 `--encrypt` + `SCHLEN_SNAPSHOT_PASSWORD`，插件模式 `GET /schlen/snapshot?encrypted=1` 仅在配置了该环境变量时返回加密信封（未配置返回 400）。真机验证加密往返、错误密码/篡改拒绝与明文不含敏感字段，原有脱敏 ZIP 保持兼容喵。
- 引擎端到端：FreeHand 0.1.5 通过 `http://127.0.0.1:8788/v1` 返回 `ENGINE_OK`；OpenCode 2.5.1 返回 `ENGINE_OK`；Grok Build 1.0.45 改用真实 `$GROK_HOME/config.toml`（`GROK_HOME=/root/.grok`）后，通过 ST「插件」页保存 wb-proxy Key +「配置 WorkBuddy Gateway 到当前实例」生成配置，`grok inspect` 识别 `User: /root/.grok/config.toml`，`grok -p "Reply with exactly ENGINE_OK"` 经 wb-proxy 返回 `ENGINE_OK`；ST「引擎」页新增 Freehand/OpenCode/GrokBuild 的 wb-proxy 启动按钮喵。
- 合规补充：FreeHand 构建源包 `freehand-main.zip` SHA256 已记录为 `e533766c822e279bd0e57641665950f751fbfb619104f919249abd31fe357138`；Alpine 逐包源码获取说明已补入 `THIRD_PARTY_NOTICES.md`喵。
- QEMU 闭包替换与真机回归（2026-12-17）：修复 `android/package-android-libs.sh` 中 `set -o pipefail` + `grep -q` 导致首条 `libz.so.1 -> libz.so` 替换竞态丢失的问题；在 20 核/40GB 远端用 repro 构建产物生成新闭包并下载替换 `schlen-runtime/prebuilt/qemu/arm64-v8a`：`libqemu-system-aarch64.so` 36,127,625 B SHA256 `4ecbf72ee8fd2ce7466fe06abfd805c24c9b1c4797dbddd5ea403cb91928c831`、`libqemu-img.so` 2,301,729 B SHA256 `54463bc813bd104322f20c3f8ef8526a24600e6dadefe682c8d5e96c094cdc1e`（APK 安装时由 AGP strip 后设备哈希为 `09b49af7...` / `a6f89bad...`）。真机验证 `libqemu-system-aarch64.so --version` 输出 QEMU 11.1.4、`libqemu-img.so --version` 输出 11.1.4；ST UI「启动 QEMU」经新闭包启动 Alpine 3.25.0 内核 7.3.7，串口自动登录后 `=== SCHLEN READY ===`，输入 `uname -a` 正常返回 `Linux (none) 7.3.7-1-virt ... aarch64`；`openQemuSession` 已改为后台线程执行，避免首次下载资产触发 `NetworkOnMainThreadException`喵。
- 未完成：更多 cn 模型与工具调用测试、PowerShell 资产、GrokBuild/FreHand/OpenCode 在 ST 终端 TUI 内的交互式回归（当前 PRoot 交互 shell 启动后进程状态需再排查）喵。

### 10.5 终端 UI / 输入法适配（2026-12-17）
- 修复系统输入法弹出时终端区域被遮挡/不收缩：根布局 `Box` 增加 `imePadding()`，`PageBody` 用 `Modifier.weight(1f)` 占据剩余高度，终端页内部终端容器改为 `weight(1f)`；输入法弹出时自动隐藏应用内键盘条，终端区域随 IME 高度缩放喵。
- 移除底部冗余命令栏（`CommandBar` / `> … 运行` 输入框）及其状态/回调，终端直接使用系统输入法与终端键盘条喵。
- `TerminalSessionHost` 监听 vtfx `TerminalSessionListener.onResize`，将列/行变化实时同步到 `runtime.resizePty()`；真机验证输入法关闭与弹出两种状态下终端区域尺寸正确变化喵。

### 10.4 其他遗留
- QEMU：`BR-get/qemu` 已归档构建补丁/日志/脚本与 15 个 `.so` 的 SHA256；新闭包已替换进 `schlen-runtime` 并完成真机启动回归，字节级与旧闭包一致仍未达成（构建路径/patchelf 布局差异），后续如需可继续校准打包脚本喵。
- `schlen-assets`：Alpine guest 85 包 / 27 种许可表达式已导出；各包源码获取与缺失许可证全文待补；FreeHand 源 tarball 校验待补喵。
- PRoot sshd 在 Android seccomp 下 `Bad system call` 待处理；MCP matdisk 实例按“先暂停、不释放不删除”处理（需要时再开启）喵。
