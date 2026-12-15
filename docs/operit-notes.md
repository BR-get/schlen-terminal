# Operit 一代工程笔记（仅借鉴，不作为引擎）

参考仓库：`https://github.com/AAswordman/Operit`（Android edition，main 分支）。Operit 2 为独立二代实现，不在本项目参考范围内。

## 可借鉴的模式

### 显式运行时生命周期
- 将运行时拆成检查（版本/前置条件）、安装/更新、启动三个阶段，避免“进入页面就自动更新”。
- 只有用户显式触发才执行安装/更新；已安装且版本相同直接启动。
- 安装过程输出结构化阶段和持续日志，失败时保留精确命令、退出码、超时状态与原始输出。
- 来源：`docs/TODO/deepseek_harness_runtime_20260814/10_explicit_runtime_lifecycle.md`

### 安装成功标记，而非依赖外层 PTY 退出码
- 交互式 PTY 中内层 shell 失败可能被外层会话掩盖；脚本应打印唯一成功标记/退出码文件。
- 失败路径打印明确错误标记，UI 显示真实诊断；未收到成功标记不进入下一步。
- 来源：`docs/TODO/deepseek_harness_runtime_20260814/05_runtime_failure_feedback.md`

### 工具权限系统
- 主开关 + 每个工具独立权限（ALLOW / ASK / FORBID），默认 ASK。
- 权限存储与 UI 请求分离，检查有超时与回调，失败可降级。
- 来源：`ui/permissions/ToolPermissionSystem.kt`

### 原始快照备份
- 快照有版本化 manifest、显式 include 列表、临时文件后原子替换、进度阶段。
- 调用方可通过选项决定是否包含终端数据，避免无意打包大目录。
- 来源：`data/backup/RawSnapshotBackupManager.kt`

### 运行时宿主边界
- Linux 运行目录、PID、日志、回环健康检查分开管理；Operit 只连接本机回环地址。
- 设备排查记录强调清理旧日志、验证真实原生模块路径，避免旧错误污染诊断。
- 来源：`docs/TODO/deepseek_harness_runtime_20260814/01_runtime_host.md`

### Shizuku / Sui 连接与授权
- 连接检查同时覆盖 `Shizuku.pingBinder()` 与 `Shizuku.getBinder().isBinderAlive`，缓存连接并定期确认 binder 仍存活。
- 明确校验服务 UID 只能是 0 或 2000；不可用时保留具体错误文本（未安装、binder 为空、UID 异常等）。
- 兼容 Sui 后端：未检测到 Shizuku 应用时，如果 binder 可用仍视为后端可用。
- 内置 `shizuku.apk` 到 assets：提取到缓存目录，通过 `FileProvider` + `ACTION_VIEW` 拉起系统安装/更新界面，并做版本比较与缓存过期。
- **重要边界**：Shizuku 用户服务运行在 UID 0 或 2000 的系统身份下，但不等于普通 Root shell；能力仍需逐项授权。
- 来源：`core/tools/system/ShizukuAuthorizer.kt`、`core/tools/system/ShizukuInstaller.kt`、`ui/features/demo/wizards/ShizukuWizardCard.kt`

### 对 Schlen Terminal 的落地补充
- `ShizukuBridgePolicy` 在主开关关闭时直接拒绝所有能力；开启后要求 `AUTHORIZED` 状态、可信 UID（0/2000）以及逐能力 `GRANTED`。
- 插件动态宿主与后续 Shizuku 桥接可以借鉴 Operit 的“安装向导 + 状态监听 + 明确错误文本 + 主开关默认关闭”结构。
- 不建议直接复制 Operit 的 Shizuku 管理逻辑；保持本项目独立实现与最小权限默认值。

## 在 Schlen Terminal 的对应落地

- `SharedAgentPackageInstaller` 使用退出码文件/成功标记判断安装结果，失败携带输出尾部。
- `OperationRegistry` 记录操作的 running/completed/failed 与诊断文本。
- `Shizuku bridge` 与后续 `ToolPermissionSystem` 保持主开关默认关闭、能力独立授权。
- `SnapshotManager` 使用版本化 manifest、SHA256 校验与恢复前校验；后续可补临时文件原子替换与进度事件。
- 多实例 Runtime 保持“实例元数据/状态/日志分开”，App 只通过 AIDL 消费。
