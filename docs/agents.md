# Agents

## Status

Design skeleton using verified upstream configuration facts.

## First engines

- Grok Build TUI
- OpenCode CLI
- Freehand (`https://github.com/microsoft/FreeHand`)
- User open shell
- DeepSeek Harness is excluded from first release.

## Freehand facts

- Repository: `https://github.com/microsoft/FreeHand`
- License: MIT
- Language: Python 3.10+; package `freehand-ai` on PyPI.
- Source install: `pip install --no-cache-dir git+https://github.com/microsoft/FreeHand`.
- Config and sessions live under `~/.freehand/` or `$FREEHAND_HOME`:
  - `config.json`
  - `auth.json` (mode 0600; credentials)
  - `AGENTS.md`
  - `sessions/`
  - `workspaces/`
- Security: Freehand has no sandbox and runs model commands with the instance user's permissions. Run it inside a PRoot or QEMU instance boundary, with explicit trust for project folders.
- Provider fields in `config.json` include `provider`, `model`, `api_base`, `api_key_env`, `auth`, `gateway`, and `mcp_servers`.

## Engine Registry

- App maintains an Engine Registry with name, version, install method, executable path, config paths, capability flags, and restart policy.
- First install model: built-in Registry plus container package-manager installation.
- Installation may use `apk`, official binary downloads, or scripts.
- Registry orchestrates upgrades and rollback.
- Users can add third-party CLI/TUI engines and custom scripts.

## Session model

- Agent sessions are top-level records.
- A session has a current Linux instance binding and may migrate to another instance.
- Migration requires a task snapshot, dependency check, credential reference check, working directory handling, environment handling, and failure rollback.
- Deleting an instance does not automatically delete the Agent session definition.
- Multiple Agent sessions run in parallel.
- All TUI/CLI sessions run in real PTYs.

## Provider and Model switching

- CC Switch integration is format-compatible rather than a UI port.
- Grok configuration facts:
  - `~/.grok/config.toml`
  - `~/.grok/auth.json`
  - `[models]`, `default`, `web_search`
  - custom provider fields include `base_url`, `api_key`, `env_key`, `api_backend`
- CC Switch Grok write behavior: replaces `models.default` and its own model table.
- OpenCode configuration facts:
  - `opencode.jsonc` / `opencode.json`
  - project and global config paths
  - fields named `provider` / `providers`
  - TUI flow uses `/connect` and `/models`
- Runtime switching policy:
  - capability flag says whether hot switch is supported
  - hot-capable engines apply immediately
  - restart-required engines prompt for confirmation
  - old session snapshot and config backup are preserved

## WorkBuddy gateway coupling

- WorkBuddy2API-Hub is not only a plugin. It is part of the Provider/Model routing layer.
- The gateway must expose per-instance and per-key prompt hook profiles so agent system prompts can satisfy WorkBuddy identity restrictions.
- Confirmed constraint: `Grok` may not appear in the WorkBuddy system prompt; rewrite it to `assit` before upstream forwarding. System prompt rewriting is default-on; user prompt rewriting is default-off and enabled per instance.
- See `docs/workbuddy2api-plan.md`.

## Verified engine source facts (2026-12-15)

- Freehand `0.1.5` shared package built and verified in both PRoot Alpine and QEMU Alpine; DeepSeek `deepseek-chat` via `openai-chat` returned `OK` in both runtimes.
- OpenCode CLI `2.5.1` is now maintained under `https://github.com/anomalyco/opencode` (`sst/opencode` redirects there), default branch `dev`, Bun `1.4.4`; upstream build supports `linux-arm64-musl` target via `packages/cli/script/build.ts`.
- OpenCode global prompt file: `~/.config/opencode/AGENTS.md`.
- Grok Build `1.0.45` (`https://github.com/xai-org/grok-build`) is Rust/Apache-2.0 with Rust `1.94.0`; `.cargo/config.toml` already defines `aarch64-unknown-linux-musl`; binary crate `xai-grok-pager-bin` outputs `xai-grok-pager`.
- Grok Build global home rules: `$GROK_HOME/rules/*.md` (default `~/.grok/rules/`), always scanned.

## Built packages (remote source build, 2026-12-15)

- OpenCode `2.5.1` package built: `prebuilt/agent-packages/opencode-2.5.1-aarch64-musl-alpine.tar.zst`, SHA256 `8e11c559cf02836831ea4d4c576d35dda20647cffbd75fef4c8fa3af014fe5f1`; musl dynamic binary requiring `libstdc++.so.6` in target rootfs.
- Grok Build `1.0.45` package built: `prebuilt/agent-packages/grok-build-1.0.45-aarch64-musl-alpine.tar.zst`, SHA256 `03d7d7a2bd93ef2f733d88700c461dc98af8b524fc605c33f8529da1aae5554b`; statically linked musl binary with embedded musl ripgrep 15.0.0.

- Dual-runtime verified on `519dbac8` (PRoot Alpine + QEMU Alpine): SHA256, install, prompt layers, CLI version/help for both OpenCode and Grok Build. QEMU guest root disk is expanded to 4 GB (compact qcow2 ~83 MB, asset version 15), and both packages were installed into the real `/opt/schlen/packages/` in the app-launched guest.

## Implemented foundations (pure JVM / Android)

- `ConfigProjectionPlanner` and `SharedConfigStore`: engine-specific config paths and append-only runtime prompt layers.
- `SharedAgentPackageInstaller`: validated atomic install/verify script planning for PRoot and QEMU roots.
- `SshRouteTable` / `SshProvisioningPlanner`: unique port allocation, per-instance authorization, connection info, QEMU hostfwd args.
- `Monitoring` / `LocalResourceSampler`: `/proc/stat`, `/proc/meminfo`, disk usage, threshold alerts.
- `Snapshots`: powered-off instance snapshot guard, credential masking, restore validation, in-memory registry.
- `SessionMigrationPlanner`: migration blockers, package/credential checks, rollback steps.

- Wired into App/AIDL and verified on-device: PRoot shared package installation from UI, PRoot config projection, instance registry/creation, SSH route allocation/QEMU hostfwd args, QEMU powered-off disk snapshot, and resource overview telemetry.
- Operit first-generation study notes are recorded in `docs/operit-notes.md` (explicit lifecycle, success markers, per-tool permission levels, manifest-based snapshots).

## Runtime wiring update (device verified)

- QEMU guest asset version 16 adds second 9p control channel (`schlenctl`) + command watcher; `py3-pip` is present in the guest. App UI QEMU install of OpenCode verified (`opencode v2.5.1`).
- Per-instance PRoot rootfs install/start verified; `SessionMigrationExecutor` performs archive/backup/rollback migration (PRoot↔PRoot verified, QEMU via 9p control implemented).
- PRoot SSH route/config writes `authorized_keys` and `sshd_config`; snapshot manager now uses temp+rename atomic writes and restore UI verified.
- Operit Shizuku study added to `docs/operit-notes.md` and `ShizukuBridgePolicy` enforces master switch/trusted UID/per-capability grants.

## Latest app wiring (device verified)

- Keystore AES-GCM credential storage + Model page provider key save; `provider.env` (0600) injection into PRoot/QEMU verified without logging secret.
- Engine launch closed loop verified: OpenCode launched from Engine page into active PRoot terminal; Agent session create/persist verified.
- QEMU per-instance rootfs (template qcow2 copy) start verified; QEMU config projection via `schlenctl` verified (`AGENTS.md` append-once).
- Snapshot delete UI added; snapshot create/restore already verified.

## Provider mapping & storage permission (device verified)

- `EngineProviderConfig`: FreeHand CLI flags, OpenCode `OPENCODE_CONFIG` overlay JSON, GrokBuild `GROK_HOME=/root/.grok` + `/root/.grok/config.toml` (full config; `GROK_CONFIG_PATH` is only a whitelisted overlay and ignores `[model.*]`); verified in PRoot rootfs without overwriting unrelated user config.
- `MANAGE_EXTERNAL_STORAGE` manifest permission + UI settings entry; after grant, QEMU guest successfully read `/mnt/sdcard` over 9p.
- Version bumped to `0.2.0` (versionCode 2); debug APK ~361.7 MB.

- QEMU asset v17 (`ttyAMA0` autologin `/bin/login -f root`) + loopback-up before engine launch verified: OpenCode started from Engine page into QEMU serial shell and its server process is running.
- Offline openssh APKs bundled in `prebuilt/alpine-extra/openssh`; PRoot SSH provisioning installs offline and writes config on port 22200, but starting sshd under PRoot hits Android seccomp `Bad system call` and remains pending.
- Debug APK now ~366.8 MB; version `0.2.0` (versionCode 2).

## Open issues

- PRoot sshd seccomp compatibility, release signing, WorkBuddy2API-Hub prompt hooks, plugin dynamic host, and real Shizuku SDK bridge remain.
- Verify remaining Freehand provider login flows and sandbox boundaries.
- Define migration manifest and credential reference format.
- Define per-engine hot-switch capability matrix after device testing.
