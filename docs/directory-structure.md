# Directory Structure

## Status

Planned Android/Gradle module structure.

## Repository layout

```text
SchlenTerminal/
├── Schlen_Terminal.md
├── docs/
│   ├── architecture.md
│   ├── runtime.md
│   ├── agents.md
│   ├── plugins.md
│   ├── storage-and-snapshot.md
│   ├── testing.md
│   ├── directory-structure.md
│   ├── task-backlog.md
│   ├── workbuddy2api-plan.md
│   └── mirrors.md
├── app/
│   └── src/main/java/.../ui/
├── runtime/
│   └── src/main/java/.../runtime/
├── aidl/
│   └── src/main/aidl/.../IRuntimeService.aidl
├── core-model/
│   ├── Room entities and DAOs
│   └── DataStore models
├── terminal/
│   ├── vtfx integration
│   └── PTY client bridge
├── agent-core/
│   ├── Engine Registry
│   ├── Provider adapters
│   └── session migration
├── plugin-api/
│   ├── stable plugin interfaces
│   └── capability declarations
├── plugin-host/
│   └── Kotlin dynamic loading and verification
├── shizuku-bridge/
│   ├── capability APIs
│   └── UserService client
└── native-runtime/
    ├── minimal PRoot entry
    ├── PTY JNI
    └── build scripts
```

## Module boundaries

- `app` depends on UI, AIDL client, and model read APIs.
- `runtime` owns long-running state and is the primary model writer.
- `aidl` is shared between `app` and `runtime`.
- `native-runtime` produces native binaries into `nativeLibraryDir`.
- `plugin-api` must not depend on `app`.
- `shizuku-bridge` exposes capability interfaces, not root semantics.

## Open issues

- Exact Gradle module names and package names.
- Whether vtfx is vendored as a source module or a pinned internal artifact.
- Placement of WorkBuddy2API-Hub package data and credential storage.
