# Task Backlog

## Status

Dependency-based task list. No fixed phase names are required.

## Current decisions incorporated

- Local use / internal testing first.
- APK below 0.5 GB.
- Minimal PRoot entry in APK; rootfs, agents, plugins, and config downloaded or imported.
- Rootfs in app-private storage.
- Compose native terminal with vtfx.
- Independent `:runtime` process with AIDL/Binder IPC.
- Room + DataStore hybrid.
- Full Shizuku integration with optional guided setup.
- Agent sessions can migrate between instances.
- Provider/Model switch uses engine capabilities and restart prompts.
- Kotlin dynamic plugin system with explicit capabilities.
- Full-machine snapshot with instance-level and global snapshots.
- First plugin target: WorkBuddy2API-Hub.
- Multiple instances need controlled network connectivity to the plugin gateway.
- First milestone: full UI skeleton plus core data model.

## Task groups

### UI skeleton and data model

- Define Room entities: Instance, AgentSession, EngineRecord, PluginRecord, ProviderProfile, SnapshotRecord.
- Define DataStore keys for settings and UI state.
- Create navigation graph with placeholders for:
  - instances
  - terminal
  - engines
  - providers
  - plugins
  - snapshots
  - permissions
  - settings
- Define AIDL contracts for runtime commands and event callbacks.
- Add JVM tests for schemas and AIDL models.

### Runtime foundation

- Build minimal PRoot entry for `nativeLibraryDir`.
- Implement download manager with manifest, hash/signature verification, atomic replace, retry, and rollback.
- Implement Alpine official minirootfs acquisition with custom source support.
- Implement rootfs import and validation.
- Implement per-instance layout and isolated `/tmp`.
- Implement PTY JNI path.

### Terminal

- Pin or vendor vtfx source.
- Connect vtfx `TerminalSession` to AIDL PTY stream.
- Implement virtual key row and IME visibility handling.
- Add instrumented PTY/IME tests after approval.

### Agents and Provider switching

- Implement Engine Registry schema and install methods.
- Add Grok Build and OpenCode adapters.
- Implement Provider profile model and config backup/atomic write/rollback.
- Add capability flags for hot switch and restart required.
- Implement session migration snapshot format.

### Plugins

- Define signed plugin package format.
- Implement Kotlin dynamic loader with read-only loading and integrity checks.
- Implement capability authorization UI.
- Integrate WorkBuddy2API-Hub as first plugin.
- Implement internal gateway route table shared by instances.
- Add `/health`-based status and failure states.

### WorkBuddy2API-Hub adaptation

- Fork or vendor the upstream gateway at a pinned commit.
- Add `wb_prompt_hook.py` and rule schema for system/user prompt rewriting.
- Add hook calls in normalized chat request paths for chat, responses, and messages.
- Ship a default rule rewriting system-prompt `Grok` to `assit`.
- Keep user prompt rewriting disabled by default and enable it per instance.
- Expose per-instance prompt profiles through a trusted source-instance header with one shared API key.
- Add dashboard editing and dry-run preview for prompt hook rules.
- Encrypt or mask plaintext `accounts/` data in snapshots and exports.

### Networking between instances

- Research host-loopback and internal route approach on Android without root.
- Validate socket bind/connect behavior under PRoot on `519dbac8`.
- Define instance-to-gateway address allocation.
- Add network capability authorization.

### Shizuku and permissions

- Implement detection, guided setup, and optional authorization flow.
- Implement read/write/shell/special-directory capability interfaces.
- Implement UserService client where needed.
- Add failure fallback and audit log.

### Snapshot

- Define snapshot manifest and hash format.
- Implement instance-level snapshots and global config snapshot.
- Implement SAF export and import validation.
- Define credential encryption or masking policy.
- Add restore tests with rollback.

## Acceptance rules

- UI placeholders must state that Runtime, Shizuku, Agent, plugin, and snapshot features are pending until their tests pass.
- Device tests require explicit approval for each build or test run.
- No PATH or environment variable changes are allowed.
- `Schlen_Terminal.md` remains the decision index.
