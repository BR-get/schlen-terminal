# Schlen Terminal — 项目设计与立项任务

你是一名资深 Android 系统工程师、Linux Runtime 工程师和产品架构师。请协助我设计并规划一个面向非 Root Android 设备的 Linux 容器与 AI Agent 工作站。

## 1. 项目目标

开发一个独立 Android App，提供完整的 Linux 用户空间、终端、Agent 引擎管理、模型切换和 Android 系统能力桥接。

它不是 Linux 发行版，也不是 Termux 的皮肤或启动器。必须独立维护 Runtime、Rootfs、实例和配置，不依赖 Termux。

核心目标是：**让 Android 设备成为可以持续运行 Linux 服务、自由使用 Shell 和切换 AI Agent 引擎的开发环境。**

## 2. 已确定的设计要求

### Linux Runtime
- 优先适配 Alpine Linux ARM64。
- 支持多个 Linux 发行版并存。
- 支持创建多个相互独立的 Linux 实例。
- 每个实例拥有独立 Rootfs、配置、工作目录、环境变量和生命周期。
- 使用独立 PRoot Runtime，不依赖 Termux。
- 面向持续运行的 Linux 容器和后台服务，而非仅在终端打开时运行。
- 提供完整、开放的 Linux Shell。
- 允许用户在 Linux 内自由安装软件包、运行程序和脚本。

### Android 文件访问
- 首次启动提供完整的权限引导。
- 请求所有文件访问权限及适用的图片、视频、音频访问权限。
- 使用 SAF 处理无法直接映射的目录授权。
- 尽可能提供 `/sdcard` 共享存储访问。
- 对 `/sdcard/Android/data`、`/sdcard/Android/obb` 等特殊目录，通过 Shizuku Bridge 尝试访问。
- 特殊目录和高权限操作必须独立授权。
- 兼容不同 Android 版本及厂商限制，不得假设所有设备权限行为相同。

### Shizuku
- 集成 Shizuku API。
- Android Native Host 负责调用 Android API 和受控 Shell。
- Linux Runtime 可以通过安全 IPC 请求 Android 能力。
- 提供结构化 Android API。
- 权限按能力独立管理，不能把 Shizuku 授权等同于 Root。
- 用户可以分别控制读取、写入、Shell、特殊目录访问等权限。

### Agent 引擎
首批支持：
- Grok Build TUI
- OpenCode CLI
- 用户开放 Shell

要求：
- TUI 和 CLI 必须运行在真实 PTY 中。
- 不允许把终端 Agent 伪装成普通聊天界面。
- 支持多个 Agent Session 并行。
- Agent 与 Linux 实例解耦。
- 允许用户自行安装第三方 CLI、TUI、脚本及自定义 Agent Engine。
- 提供 Engine Registry、安装管理、启动管理和会话管理。
- 不要将 DeepSeek Harness 列为首发引擎。

### 模型与 Provider
- 集成 CC Switch 的相关能力。
- 支持在不同 Agent 中切换模型和 Provider。
- 研究 CC Switch 的实际配置格式、兼容性和实现方式。
- 不要未经调查就直接移植桌面 UI。
- 不得假设所有 Agent 的配置和切换机制相同。
- 明确运行中的会话是否需要重启才能应用新配置。

### 插件
- 提供开放的插件系统。
- wb-proxy 作为可选插件，而不是 Runtime 的必要组件。
- 插件可独立安装、配置、启动、停止和卸载。
- 允许未来扩展其他 Linux 服务、API 网关及工具。

### 终端
- 使用独立 PTY Backend 和 Terminal Core。
- Native Renderer 与 Web Renderer 并存。
- 正确支持 ANSI、TrueColor、交互式 TUI、滚动缓冲、选区、复制粘贴和多会话。
- 支持命令高亮。
- 优先考虑手机端操作体验。

### 输入法与虚拟键盘
- 兼容 Android 系统输入法，包括中文输入和组合输入。
- 提供独立虚拟全键盘。
- 全键盘包含 Ctrl、Alt、Esc、Tab、方向键、Home、End、PgUp、PgDn、F1–F12 等。
- 系统输入法打开时自动隐藏虚拟全键盘。
- 系统输入法关闭后恢复原先的虚拟键盘状态。
- 不得破坏正常输入法候选词和组合输入行为。

### 后台运行
- 以持续运行 Linux 实例及服务为最高优先级。
- 使用 Android Foreground Service 管理长期运行任务。
- 用户明确启动并授权后台任务。
- 关闭终端页面不应自动杀死 Linux 实例。
- 提供实例状态、进程状态、资源监控和异常恢复。
- 如实处理 Android 后台限制，不得承诺永不被系统终止。

## 3. 技术选型要求

优先研究：
- Kotlin
- Android SDK
- Jetpack Compose
- C/C++ PRoot 与 PTY
- Rust（如确实有必要）
- TypeScript（仅用于 Web Terminal 等必要部分）

参考项目：
- PRoot：https://github.com/proot-me/proot
- PRoot Android 实现：https://github.com/oonid/pr
- Shizuku API：https://github.com/RikkaApps/Shizuku-API
- vtfx：https://github.com/google/vtfx
- xterm.js：https://github.com/xtermjs/xterm.js
- CC Switch：https://github.com/farion1231/cc-switch

以上仅为调研起点。允许使用 Web Search、GitHub、Fetch、无头浏览器、代码分析及其他可用工具，寻找更合适的开源实现。

不要为了技术新颖而增加不必要的技术栈，也不要把所有逻辑塞进一个巨型文件。

## 4. 你的工作方式

**不要直接开始大规模编码，也不要自行编造尚未确定的产品需求。**

首先：
1. 阅读并验证相关开源项目、官方文档和 Android 系统限制。
2. 研究 PRoot 在非 Root ARM64 Android 上的真实能力和限制。
3. 调查 Alpine ARM64 Rootfs 的构建、初始化和维护方案。
4. 研究持续运行容器、Foreground Service、Shizuku、SAF、PTY 和终端渲染的可行实现。
5. 调查 Grok Build TUI、OpenCode CLI、CC Switch 的真实安装方式、配置机制和兼容性。
6. 搜索可直接复用、适合修改或值得参考的开源项目。

所有研究结论必须区分：
- 已经通过代码或官方资料验证
- 有依据但尚未验证
- 暂时的架构建议
- 尚待我决定的问题

不要虚构仓库、API、配置项、项目能力或兼容性。

## 5. 交互式需求确认

这是非常重要的要求：

你必须主动使用可用的提问工具、交互式问答工具或逐轮对话向我提出问题。

不要一次性抛出几十个问题，也不要只在文档末尾列一份问题清单。

具体规则：
- 每轮提出少量有实际意义的问题。
- 优先询问会影响整体架构的决定。
- 对每个问题说明不同选项的实际影响。
- 可以给出你的推荐，但必须保留我的决定权。
- 我回答后，更新设计记录，再继续询问下一组问题。
- 已经确定的事项不要反复询问。
- 遇到相互冲突的需求，指出冲突并让我决定。
- 不要把你的建议擅自记录成我的决定。
- 如果问题需要先调查，先使用工具调查，再提问。
- 不要为了凑问题而提出无意义的选择题。
- 可以在必要时提出开放式问题。
- 如果工具支持交互式表单，可以适当使用，但不要一次创建过大的问卷。

## 6. 最终交付目标

通过调研和多轮需求确认，形成完整的项目设计文档，包括：

- 产品定位与功能边界
- Android App 架构
- Linux Runtime 与 Rootfs 管理架构
- 多发行版、多实例管理模型
- 文件系统和 Android 存储授权方案
- Shizuku Bridge 与权限模型
- PTY、终端渲染和输入系统
- Agent Engine Registry
- CC Switch 集成方案
- 插件系统
- 持续运行和后台服务管理
- 数据模型与配置格式
- 安全模型
- 开源依赖及许可证审查
- 测试策略与设备兼容性
- 完整目录结构
- 开发任务清单及验收标准

不强制采用 Phase 阶段划分。可以根据技术依赖组织任务，但不要为了形式把项目切成固定开发阶段。

**现在先开始调研。完成第一轮有价值的验证后，向我提出第一组真正需要我决定的问题。不要直接输出一份未经确认的最终架构。**

## 7. 工作约束与第一轮调研记录

### 7.1 用户已确认的工作约束（2026-12-14）

- `Schlen_Terminal.md` 始终保存在当前工作目录 `G:\project\SchlenTerminal` 中；后续设计记录继续写回这一份文件。
- 不修改、不追加 PATH 或其他环境变量，不安装会改写 PATH 的工具链。
- 工作应持续推进，不因单轮回答随意停止；需要用户决策时再提出问题。
- 需要用户决策时，先用工具完成必要调研或验证，直接输出详细解释，再用提问工具询问；用户选择后写回设计文件再继续。
- 操作设备前必须先询问并取得明确同意。
- 初期适配目标：Redmi Turbo 4 Pro，型号标识 SM8735。

### 7.2 调研环境与边界

- 工作目录已确认：`G:\project\SchlenTerminal`。
- Shell：PowerShell 7.6.11。
- 本机可用命令：`git`、`python`、`node`、`adb`；本轮没有对任何设备执行 `adb` 命令。
- 当前会话没有浏览器或网页自动化工具。本轮没有进入浏览器验证阶段；项目也尚未进入 UI 实现。
- GitHub REST API 遇到速率限制，但 GitHub 网页、`raw.githubusercontent.com`、Alpine 与 Android 官方文档可访问。
- 只读克隆了 `proot-me/proot` 与 `oonid/pr` 做源码验证，记录完成后会清理该临时目录。

### 7.3 已通过代码或官方资料验证的结论

#### PRoot 与 Android Runtime

- PRoot 官方手册明确：PRoot 是用户空间的 `chroot`、`mount --bind` 与 `binfmt_misc` 实现，依赖 `ptrace` 拦截和翻译系统调用；guest 内核不参与，guest 直接使用 host 内核资源。
  - 来源：`proot-me/proot` 的 `doc/proot/manual.rst`，https://github.com/proot-me/proot/blob/master/doc/proot/manual.rst
- PRoot 的 `-0` / `--root-id` 和 `-i 0:0` 只伪装用户身份并模拟少量特权操作，手册明确说明它远弱于真正的 `fakeroot`。
- `-R` 与 `-S` 会绑定一组推荐路径，包括 `/dev`、`/proc`、`/sys`、`/tmp`、`/run`、DNS 与用户目录；具体绑定集应按 App 的安全边界裁剪，不应机械照搬。
- PRoot 上游许可证为 GPL-2.0-or-later。
  - 来源：`proot-me/proot` 的 `COPYING`，https://github.com/proot-me/proot
- `oonid/pr` 的源码文档记录了在 Android app 进程内运行 PRoot 的实测约束：
  - app 私有目录中的文件被 W^X / SELinux 阻止执行；`nativeLibraryDir` 中的 `apk_data_file` 可执行。
  - 通过 `PROOT_LOADER` 指向 `nativeLibraryDir` 中的独立 loader，可在 targetSdk 35/36 下执行 guest 程序。
  - Zygote 的 seccomp BPF 过滤会阻断或陷阱部分 syscall；需要专用 SIGSYS handler。已记录的处理包括 `chdir`、`fchdir`、`getcwd`、`renameat2`、`faccessat2`、`linkat`、`clone3`、UID/GID 设置等。
  - `openat` 与 `fstatat64` 在默认 handler 中返回 `ENOENT` 对 musl 动态链接器很关键，错误码选择会改变库搜索行为。
  - `adb run-as` 进程没有 app 的 seccomp 过滤，测试结果可能比真实 app 进程乐观。
  - 来源：`oonid/pr` 的 `docs/important-notes.md`、`docs/targetsdk35-compatibility.md`、`docs/proot-improvement.md`，https://github.com/oonid/pr
- `oonid/pr` 报告的验证范围包括 Android 16/17 与 Samsung 设备上的 Alpine、Debian/Ubuntu、`apk`、`apt`、GCC、Rust 与 91 项容器内测试。该结果不能直接外推到 Redmi Turbo 4 Pro 或 HyperOS。

#### Alpine ARM64 Rootfs

- Alpine 官方提供 aarch64 minirootfs，并提供 `.sha256` 与 `.asc` 校验文件。
  - 来源：https://alpinelinux.org/downloads/
- PRoot 不做真实挂载，`-b` 是系统调用层的虚拟路径绑定。Rootfs 宜放在 app 私有目录；`/sdcard` 的模拟存储/FUSE 不提供可靠的权限、属主和执行语义，不适合作为可执行 rootfs 的长期位置。
- `oonid/pr` 的实现给每个容器独立 `/tmp`，并把 proot 临时文件与 SIGSYS 日志留在 app cache，避免容器间共享 socket、锁文件和残留。
  - 来源：`oonid/pr` 的 `docs/important-notes.md`，https://github.com/oonid/pr

#### Android 后台、权限与 Shizuku

- Android 13+ 的 `POST_NOTIFICATIONS` 控制包括前台服务通知在内的通知显示；启动前台服务本身不需要该权限，但服务必须显示持续通知。
  - 来源：https://developer.android.com/develop/ui/views/notifications/notification-permission
- Android 14+ 要求每个前台服务声明 `foregroundServiceType`。候选类型包括 `specialUse`；Google Play 对类型用途有审查要求。`dataSync` 受 Android 15 的运行时长限制影响。
  - 来源：https://developer.android.com/about/versions/14/behavior-changes-14、https://developer.android.com/about/versions/15/behavior-changes-15
- `startForegroundService()` 后必须在 5 秒内调用 `startForeground()`，否则系统会停止服务并可能造成 ANR。
  - 来源：https://developer.android.com/about/versions/oreo/background
- Android 13+ 的媒体权限拆分为 `READ_MEDIA_IMAGES`、`READ_MEDIA_VIDEO`、`READ_MEDIA_AUDIO`；Android 14+ 增加部分媒体选择授权。
  - 来源：https://developer.android.com/about/versions/13/behavior-changes-13、https://developer.android.com/about/versions/14/behavior-changes-14
- `MANAGE_EXTERNAL_STORAGE` 可访问部分共享存储，但仍不能写 `/Android/data`、`/sdcard/Android` 及其他应用私有目录，并且 Google Play 只允许特定核心用途。
  - 来源：https://developer.android.com/training/data-storage/manage-all-files、https://support.google.com/googleplay/android-developer/answer/10467955?hl=en
- SAF 的 `ACTION_OPEN_DOCUMENT_TREE` 配合 `takePersistableUriPermission()` 可持久化目录树访问；授权对象是 content URI 能力，不是裸 Linux 路径。
  - 来源：https://developer.android.com/reference/android/content/Intent#ACTION_OPEN_DOCUMENT_TREE、https://developer.android.com/reference/android/content/ContentResolver
- Shizuku 官方文档说明：server 以 root 或 ADB 身份运行，通过 Binder 向已授权 App 提供系统 API 调用能力；`UserService` 运行在 UID 0/2000 进程，部分 `Context` API 不可用。非 root 模式依赖无线调试或电脑 ADB，重启后可能需要重新授权。
  - 来源：https://github.com/RikkaApps/Shizuku-API、https://shizuku.rikka.app/guide/setup/
- IME 与输入相关官方 API 包括 `InputConnection.setComposingText()`、`commitText()`、`KeyEvent`、`Modifier.onKeyEvent`、`onPreviewKeyEvent`、`onInterceptKeyBeforeSoftKeyboard`、`TextFieldValue.composition`。
  - 来源：https://developer.android.com/reference/android/view/inputmethod/InputConnection、https://developer.android.com/reference/kotlin/androidx/compose/ui/text/input/TextFieldValue

#### PTY 与终端渲染

- Android 上可通过 JNI 使用 `/dev/ptmx`、`grantpt`、`unlockpt`、`ptsname_r`、fork、setsid、`TIOCSWINSZ` 建立真实 PTY。`oonid/pr` 的 `ptyjni.c` 提供了可参考的实现形态。
- Termux 的 `terminal-emulator` 与 `terminal-view` 具有 Apache-2.0 许可例外；Termux 项目整体使用 GPLv3，需逐目录核对。
  - 来源：https://github.com/termux/termux-app、https://raw.githubusercontent.com/termux/termux-app/master/LICENSE.md
- xterm.js 类型定义中确实存在 `onData`、`write()`、`open()`、`onResize`、`loadAddon`、`dispose`；没有名为 `terminal.integrated` 的 xterm.js 接口。
  - 来源：https://raw.githubusercontent.com/xtermjs/xterm.js/master/typings/xterm.d.ts
- Google `vtfx` 是 Compose 原生终端实现。README 明确支持 IME 组合输入、候选词/预测/自动更正转换、TrueColor、OSC8、kitty keyboard/graphics、滚动搜索与 CJK 字符宽度；无 WebView、无 native code，依赖 Kotlin 与 Jetpack Compose。许可证 Apache-2.0。尚未发布 Maven Central，公开 API 可能在 1.0 前变化，minSdk 29。
  - 来源：https://github.com/google/vtfx
- Termux 仓库整体为 GPLv3 only，但 `terminal-emulator` 与 `terminal-view` 继承 Apache-2.0 例外。
  - 来源：https://raw.githubusercontent.com/termux/termux-app/master/LICENSE.md

#### Agent 引擎与 CC Switch

- Grok Build 官方仓库为 `xai-org/grok-build`，Rust 实现，Apache-2.0。官方发布安装命令为：
  - `curl -fsSL https://x.ai/cli/install.sh | bash`
  - `irm https://x.ai/cli/install.ps1 | iex`
- 官方 README 只列出 macOS、Linux、Windows 预编译二进制；Android 容器内的 Linux ARM64 二进制兼容性尚未验证。
- Grok Build 配置位于 `~/.grok/config.toml`，登录信息位于 `~/.grok/auth.json`；模型可通过 `-m`、`/model`、Ctrl+M 切换；自定义 provider 使用 `[model.<name>]` 下的 `base_url`、`api_key`、`env_key`、`api_backend`。
  - 来源：https://github.com/xai-org/grok-build、https://github.com/xai-org/grok-build/blob/main/crates/codegen/xai-grok-pager/docs/user-guide/05-configuration.md
- OpenCode CLI 官方 README 提供安装脚本、`npm i -g @opencode/cli`、Bun/pnpm/yarn、brew 与独立二进制；发布包通过 postinstall 选择原生二进制，不应假设运行时必须常驻 Node/Bun。项目使用 MIT 许可。
  - 来源：https://github.com/sst/opencode、https://opencode.ai/docs/
- OpenCode 配置支持项目级 `opencode.jsonc`、全局 `~/.config/opencode/opencode.json(c)` 与 `/etc/opencode`；TUI 中存在 `/connect` 与 `/models`，配置字段示例为 `"model": "provider/model"`。
- CC Switch 官方支持列表包括 Grok Build、OpenCode、Claude Code、Codex、Gemini CLI 等；主配置位于 `~/.cc-switch/cc-switch.db`（SQLite）、`settings.json`、`live-state.json`。
  - 来源：https://github.com/farion1231/cc-switch
- CC Switch 对 Grok Build 的 live 配置写入 `~/.grok/config.toml` 的 `models.default` 与 `[model."name"]`；对 OpenCode 写入 `~/.config/opencode/opencode.json(c)` 的 provider 和 model 字段。
- 官方 CC Switch 是 Tauri 桌面应用，主要面向 Windows/macOS/Linux 图形环境；本次调研未见 Android/移动端适配。桌面 UI 不适合直接移植。
- 切换后的会话行为按 Agent 不同：已有资料显示 Grok/Codex 类修改后需要重启，OpenCode 可在 CLI 内选择模型。具体行为需要逐 Agent 实测确认。

### 7.4 有依据但尚未验证的结论

- Proot 报告的真实内核版本是伪造值，例如 `6.17.0-pr`；不能据此推断设备内核。
- HyperOS 对 Foreground Service、电池优化、自启动、文件访问和 Shizuku 的厂商限制需要真机验证，不能从 AOSP 文档直接推断。
- DocumentsUI 是否允许用户把 `Android/data`、`Android/obb` 选为可写目录树，以及 Shizuku 在这些目录上的实际读写能力，需要 Redmi/HyperOS 实测。
- Grok Build Linux ARM64 二进制能否在 Alpine ARM64 PRoot 中运行，浏览器登录流程如何桥接，尚未实测。
- OpenCode 独立二进制在 musl 容器中的兼容性、Grok Build 与 OpenCode 的运行中会话热切换行为，尚未实测。

### 7.5 已通过设备只读采集验证的设备信息（2026-12-14）

用户明确授权对串行号 `519dbac8` 执行只读信息采集。已执行命令范围：`adb devices -l`、`adb shell getprop`、`adb shell uname -a`、`adb shell getenforce`、`adb shell id`、`adb shell wm size`、`adb shell wm density`、`adb shell df -h /data /sdcard`。未安装、未重启、未写设备文件。

| 项目 | 采集结果 |
|---|---|
| 设备串行号 | `519dbac8` |
| 厂商 | `Xiaomi` |
| 型号 | `25053RT47C` |
| 产品代号 | `onyx` |
| 板型 / hardware | `sun` / `qcom` |
| SoC 型号属性 | `SM8735` |
| CPU ABI | `arm64-v8a` |
| Android 版本 | `17`（API 37） |
| System 版本 | `17` |
| 安全补丁 | `2026-10-01` |
| 构建 ID | `CP2A.260605.016` |
| 版本增量 | `17OS4.0.261113.222007826.QCPECN.S` |
| 构建类型 | `user` / `release-keys` |
| MIUI 属性 | `V816` |
| 内核版本 | `6.6.118-android15-8-g0908354dac1b-ab16143355-4k #1 SMP PREEMPT Thu Aug 20 09:40:32 UTC 2026 aarch64 Toybox` |
| SELinux | `Enforcing` |
| adb shell 身份 | `uid=2000(shell)`，`context=u:r:shell:s0` |
| 分辨率 | `1280x2772` |
| 密度 | `520` |
| `/data/user/0` 容量 | 479G，已用 363G，可用 116G |
| `/storage/emulated` 容量 | 479G，已用 363G，可用 116G |

结论：SM8735 已由设备属性直接验证；设备为 ARM64。Android 17 / API 37 与 4K 内核 `6.6.118` 已验证。HyperOS 显示属性为 `V816`，版本增量中含 `17OS4.0`；完整品牌版本名仍以系统“关于本机”页面为准。

### 7.6 用户已决定的首组架构选择（2026-12-14）

1. 允许对 Redmi Turbo 4 Pro 执行只读 `adb` 信息采集；采集范围见 7.5。
2. 原生 Runtime 的许可边界：先按“仅本地自用”推进。设计仍保留许可边界记录；任何未来分发都需要重新审查 GPL 源码与许可通知义务。
3. Rootfs 默认放在 App 私有目录；`/sdcard` 用于用户数据、导入导出和 SAF 授权目录。
4. 首发主终端渲染器：Compose 原生优先；Web Renderer 保留后续扩展接口。

### 7.7 用户已决定的第二轮架构选择（2026-12-14）

1. 首发分发范围：本地自用/内测；暂不按 Google Play 审核要求约束首版。
2. PRoot 原生 Runtime 不打包进初始 APK：进入 App 后下载；初始 APK 小于 0.5 GB；同时支持下载和导入。
3. Alpine rootfs 首次获取：下载官方 minirootfs；允许用户换源；保留用户自行导入路径。
4. 会话与容器的进程模型：使用独立 `:runtime` 进程；主 UI 与 Runtime 分离。
5. 用户选择“APK 只内置很小 loader 在 `nativeLibraryDir`，运行时下载 PRoot 主体和 rootfs，用 loader 代理执行”（方案 1）。
6. 在保持方案 1 的前提下，首个可验证交付采用“内置最小 PRoot 入口”：APK 内置经过裁剪的最小 PRoot 原生入口，运行时下载 rootfs、Agent、插件与配置；不把完整 Runtime 主体塞进初始 APK。
7. 独立 `:runtime` 进程与主 UI 的 IPC 采用 AIDL/Binder。
8. Compose 原生终端核心首个实现直接集成 `vtfx`，接受其尚未发布 Maven Central 和公开 API 可能变化的风险。
9. 容器与实例元数据持久化采用 Room + DataStore 混合方案：Room 管实例、会话、引擎和插件记录，DataStore 管轻量设置与 UI 状态。
10. Shizuku Bridge 首版完整集成：覆盖读取、写入、Shell、特殊目录访问能力，并保留独立授权与失败降级。
11. 首版 Agent Engine 采用内置 Registry + 容器包管理器安装：App 维护引擎目录与版本元数据，在 Alpine 内通过 apk、官方二进制下载或脚本完成安装，Registry 编排升级和回滚。
12. Agent 会话与 Linux 实例采用可迁移模型：Agent 会话是顶层对象，允许在不同 Linux 实例之间迁移；迁移时需要处理工作目录、环境变量、引擎配置、凭据引用、依赖和运行状态。
13. 运行中切换 Provider/Model 按引擎能力处理：可热切的引擎立即应用；需要重启的引擎提示用户确认，并保留旧会话快照或配置备份。
14. 插件系统首版采用 App 内 Kotlin 动态加载模型；插件按能力显式授权，包括 network、filesystem、shizuku、agent-ipc 等。
15. 数据备份与恢复首版目标为整机快照：覆盖 rootfs、会话状态与全部配置；需要单独设计一致性快照、体积控制和失败恢复。
16. 整机快照默认存储在 App 私有目录，支持用户显式导出到 SAF 授权目录。
17. 整机快照粒度采用“实例级快照 + 全局配置快照”：每个 Linux 实例单独快照，Room/DataStore、Provider、引擎和插件清单另有全局快照；恢复时可按实例选择。
18. Shizuku 采用可选强制引导：App 提供检测、安装跳转和授权引导；未授权时普通文件访问仍可用，特殊目录相关能力显示不可用。
19. 首个开发里程碑采用“完整 UI 骨架优先”：先把实例、引擎、插件、快照等页面和 Room/DataStore 模型搭齐，再接 Runtime。
20. 真机验证采用“里程碑构建后询问安装”：PC 上完成构建与静态检查；需要安装到 `519dbac8` 或运行设备测试前单独征求同意。
21. 设计文档后续拆分为 `docs/` 多文件；`Schlen_Terminal.md` 保留为总入口、需求基线与决策摘要。
22. 首个插件目标定为 `niyouqianma/workbuddy2api-hub`；它提供 OpenAI 兼容 API 网关，须与模型切换和 Provider Registry 联动。
23. 为支持该插件，多个 Linux 实例之间需要可控网络互通；Android 无 Root 环境下的具体网络实现方式需要先做真机验证。
24. 加入 WorkBuddy2API-Hub 专项计划：需要修改或重写该插件，使各 Linux 实例可连接其服务，并支持 Agent 传入的 system prompt 与 user prompt hook；已确认 WorkBuddy 不允许系统提示词出现 `Grok`，需要将相关身份表达改写为 `assit` 等安全表达。
25. WorkBuddy2API-Hub 实现路线：Fork 上游并做最小改造，固定 commit 后保留上游网关能力，新增 prompt hook、路由表和快照安全。
26. user prompt hook 默认关闭，按实例显式开启；system prompt 默认启用 `Grok -> assit` 规则。
27. 多实例身份识别采用“统一 API Key + 来源 Header”：所有实例共用一个 Key，用来源实例 Header 选择 prompt 规则与路由配置；需要记录其审计与限流粒度下降的风险。

### 7.8 已验证的 PROOT_LOADER 机制与运行约束

- PRoot 上游源码 `src/execve/enter.c` 中，`get_loader_path()` 读取 `PROOT_LOADER` 环境变量；未设置时才调用 `extract_loader()` 把内置 loader 解压到临时文件。
  - 来源：https://raw.githubusercontent.com/proot-me/proot/master/src/execve/enter.c
- `oonid/pr` 的 `src/pr-cli/src/shared.rs` 定义了 `get_native_loader()`，返回 `<nativeLibraryDir>/libproot-loader.so`，并把 `PROOT_LOADER=<nativeLibraryDir>/libproot-loader.so` 加入启动环境；`get_native_proot()` 同样从 `nativeLibraryDir` 取 `libproot.so`。
  - 来源：https://github.com/oonid/pr
- Android W^X / SELinux 实测结论：app 私有目录中的文件被标为 `app_data_file`，`untrusted_app` 进程不能 `execve`；`nativeLibraryDir` 中的文件标为 `apk_data_file`，允许执行。
  - 来源：`oonid/pr` 的 `docs/important-notes.md`、`docs/targetsdk35-compatibility.md`
- 对当前选型的直接约束：
  - 下载到 app 私有目录的 PRoot 主 ELF 不能直接 `execve`，需要由位于 `nativeLibraryDir` 的极小原生 loader 代理执行。
  - 如果采用 PRoot 自带 loader，它必须与目标 PRoot 的 ABI、权限模型和 Android target SDK 兼容；方案能否绕过 PRoot 主程序自身的 `execve` 限制仍需要真机最小样机验证。
  - `PROOT_LOADER` 只替换 guest 程序的执行代理路径，不能让任意 app-data 原生 ELF 自动获得可执行权限。因此首版仍需一个 APK 内置原生入口，并把下载内容限定为数据、脚本或由已授权 loader 处理的客体。
  - 下载组件必须做版本绑定、签名或哈希校验、原子替换、失败回滚和完整性重试；官方源与自定义源都走同一校验管线。

### 7.9 暂时实测与架构建议（不是用户决定）

- 设备只读检查发现已安装 `com.termux`，但没有发现 `moe.shizuku.privileged.api`；Shizuku 是否可用仍未实测。
- `cmd power` 提供 `set-wakelock`、`set-prox`、`set-fixed-performance-mode-enabled` 等开发命令；这些只用于分析设备行为，不会作为正式 App 的后台保活方案。
- Android 官方文档已验证：Bound Service 允许组件通过 `bindService()` 建立连接并实现跨进程调用；AIDL 用于进程间传递 Parcelable 接口；`Service` 可通过 manifest 的 `android:process` 放入独立进程。
  - 来源：https://developer.android.com/develop/background-work/services/bound-services、https://developer.android.com/guide/components/aidl、https://developer.android.com/guide/topics/manifest/service-element
- 实例生命周期放在 `:runtime` 进程与 Foreground Service 中；终端 Activity 只是会话视图，关闭页面不结束实例。
- PRoot 原生层、PTY JNI、会话管理、Agent Registry、Provider 适配器和 Plugin 运行时分开成独立模块，避免单文件巨石结构。
- 下载式 Runtime 采用“APK 内置最小 PRoot 入口 + 可下载 rootfs/Agent/插件/配置”；首个验证目标是在独立 `:runtime` 进程中启动最小 PRoot 入口，加载下载的 Alpine rootfs，并打开真实 PTY。
- Compose 原生终端核心按用户决定直接集成 `vtfx`；Termux `terminal-view` / `terminal-emulator` 仅作为失败回退选项保留，不进入首版架构。
- Room + DataStore 以 `:runtime` 进程为主要写入方；UI 通过 AIDL 查询和订阅状态，避免两个进程同时修改实例元数据。
- Shizuku 首版按能力拆分授权与审计日志：读取、写入、Shell、特殊目录分别授权；Shizuku 授权状态不得显示为 Root。
- Agent 会话采用顶层 Session 记录，实例绑定作为当前运行位置；迁移时生成任务快照，目标实例完成依赖和凭据检查后再切换。会话历史与实例历史分别保存，删除实例不自动删除 Agent 会话定义。
- App 内 Kotlin 动态加载插件必须以签名校验、版本绑定和只读加载为前提；动态加载文件放在受控目录，不加载用户随手选择的任意 JAR/DEX。加载器、插件 API 与宿主能力之间设置稳定接口，避免插件直接持有应用全局上下文。
- 整机快照采用分层设计：先冻结实例并保存元数据、配置和会话状态，再对 rootfs 做一致性文件快照；恢复时先校验清单与哈希，再原子切换到新实例目录。
- 快照默认目录位于 App 私有存储；导出通过 SAF 写入用户选择的目录，导出包包含清单、哈希和版本信息，导入时不信任外部路径本身。
- 首个开发里程碑以完整 UI 骨架和数据模型为主；设备和 Runtime 相关能力先以明确占位和状态展示，避免把未验证能力表现为已实现。
- CC Switch 集成采用“格式兼容与配置适配器”路线：读取/写入目标 Agent 的真实配置文件，提供备份、原子写入和回滚；不移植桌面 UI。
- 后续设备操作先询问；未经许可不进行 `adb install`、重启、文件写入、应用安装或日志抓取。

### 7.10 尚待用户决定的问题

以下问题会在对话中逐组询问，本文件暂不把建议写成用户决定：

1. Android 17 的 `:runtime` 进程如何保持长期存活并降低 HyperOS 电池策略影响，需要先做设备实测。此为调研/实测项，暂不需要用户决策。
2. vtfx 集成方式：它尚未发布 Maven Central；实现前需确定采用源码模块、内部制品仓库还是 JitPack，并固定提交版本。此为工程实施项，先验证后再决定。
3. Shizuku 首版完整集成需要在 HyperOS 上验证授权流程、`UserService` 可用性、特殊目录访问和失败降级；设备操作前会单独询问。
4. Agent 会话跨实例迁移需要定义快照格式、依赖可用性检查、凭据引用策略与失败回退；属于详细设计阶段，先记录为工程任务。
5. Kotlin 动态插件需要先确定插件包格式、签名链、API 版本和沙箱边界；这是高风险工程项，进入实现前要单独输出设计。
6. 整机快照需要先确定冻结策略、rootfs 文件系统快照方式、恢复原子性和导出包格式；进入实现前要单独输出设计。
7. `workbuddy2api-hub` 以 Python 3.9+ 运行，默认 API 地址为 `http://127.0.0.1:8788/v1`，提供 `/health`、`/v1/models`、`/v1/chat/completions`、`/v1/responses`、`/v1/messages`；仓库许可证 MIT。README 明确警告上游对非官方客户端的识别与拦截从 2026-10-23 起收紧，可用性风险由使用者承担。
8. `workbuddy2api-hub` 的账号凭证以明文 JSON 放在 `accounts/`，用量流水在 `usage/`，设置在 `accounts/settings.json`；整机快照和导出必须明确加密或脱敏策略。
9. `workbuddy2api-hub` 作为 Provider/Model 路由的一部分：Provider 切换需同时管理 base URL、API key 引用、模型白名单、realm 绑定、健康状态和重启要求。

### 7.11 文档拆分计划

- `Schlen_Terminal.md`：项目总入口、原始需求、工作约束、设备信息、已确认决策索引。
- `docs/architecture.md`：Android 模块、进程、AIDL、Foreground Service、权限与状态流。
- `docs/runtime.md`：PRoot 入口、下载/导入、rootfs、实例生命周期、PTY 与终端核心。
- `docs/agents.md`：Engine Registry、Grok Build、OpenCode、可迁移会话、Provider/Model 切换。
- `docs/plugins.md`：Kotlin 动态插件、能力授权、签名、版本与生命周期；首个插件 `workbuddy2api-hub` 与实例网络。
- `docs/workbuddy2api-plan.md`：WorkBuddy2API-Hub 专项改造、prompt hook、多实例路由和验收标准。
- `docs/mirrors.md`：镜像源优先级、地区推荐和完整性规则。
- `docs/dual-runtime.md`：PRoot + QEMU TCG 双引擎已确认决策与边界。
- `docs/storage-and-snapshot.md`：Room/DataStore、文件访问、Shizuku Bridge、整机快照。
- `docs/testing.md`：设备兼容、真机验证、测试矩阵与验收标准。
- `docs/directory-structure.md`：完整目录结构与模块边界。
- `docs/task-backlog.md`：按依赖组织的开发任务清单和验收标准。

### 7.12 终端核心选型补充验证

- vtfx README 明确支持 IME 组合输入、候选词/预测/自动更正转换、TrueColor、OSC8、kitty keyboard/graphics、滚动搜索与 CJK 字符宽度；无 WebView、无 native code，依赖 Kotlin 与 Jetpack Compose；许可证 Apache-2.0；尚未发布 Maven Central，公开 API 可能在 1.0 前变化，minSdk 29。
  - 来源：https://github.com/google/vtfx
- Termux 仓库整体为 GPLv3 only，但 `terminal-emulator` 与 `terminal-view` 继承 Apache-2.0 例外；这是 Compose 原生终端核心的备选路径。
  - 来源：https://raw.githubusercontent.com/termux/termux-app/master/LICENSE.md
- AIDL/Binder 将承载会话控制、PTY 输入输出、实例状态与事件订阅；`Service` 可通过 manifest 的 `android:process` 放入 `:runtime` 进程。
  - 来源：https://developer.android.com/develop/background-work/services/bound-services、https://developer.android.com/guide/components/aidl、https://developer.android.com/guide/topics/manifest/service-element
- vtfx 的最小会话接口形态为 `TerminalSession(connection = { bytes -> ... }, clipboard, urlOpener)`；主机输出通过 `session.feed(bytes)` 输入，Compose 层用 `Terminal(session, ...)` 渲染。
  - 来源：https://github.com/google/vtfx
- Shizuku API 的官方入口包括 `checkSelfPermission()`、`requestPermission()`、`addRequestPermissionResultListener()`、`ShizukuBinderWrapper`、`bindUserService()` / `UserServiceArgs`。`UserService` 以 root(UID 0) 或 shell(UID 2000) 身份运行，且不是完整 Android 应用进程；`newProcess` 已被标记为准备移除，官方说明它缺乏 TTY 支持。
  - 来源：https://github.com/RikkaApps/Shizuku-API
- Provider/Model 适配字段复核：Grok 配置文件存在 `[models]`、`default`、`web_search`；自定义模型文档覆盖自定义端点和第三方 provider。CC Switch 的 Grok 写入逻辑只替换 `models.default` 和自身写入的模型表；OpenCode 配置读取 `opencode.jsonc` / `opencode.json`，并兼容 `provider` 与 `providers` 字段。OpenCode 官方 Provider 文档给出 `/connect` 选择 provider、输入凭据，再用 `/models` 选择模型。
  - 来源：https://github.com/xai-org/grok-build、https://opencode.ai/docs/providers/、https://github.com/farion1231/cc-switch
- Android 14+ 对 Dynamic Code Loading 有明确安全要求：动态加载的 DEX/JAR/APK 文件必须标记为只读，否则系统抛异常；官方建议尽量避免动态加载，必须加载时先做完整性校验。
  - 来源：https://developer.android.com/about/versions/14/behavior-changes-14#security
- Android 10+ 可让 APK 内嵌 DEX 直接运行以降低本地代码被篡改的风险；这与“下载后动态加载插件”是两条不同路径，前者保护 APK 自身 DEX，后者需要独立的签名与只读约束。
  - 来源：https://developer.android.com/privacy-and-security/security-dex
