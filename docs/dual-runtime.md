# Dual Runtime Architecture

## Status

Approved plan summary, 2026-12-15. This file records the confirmed PRoot + QEMU dual-engine decisions. It does not claim implementation is complete.

## Product decisions

- PRoot and QEMU TCG are first-class runtimes.
- The user must explicitly choose Runtime for every new instance.
- Runtime and distribution are decoupled.
- Initial guest architecture for QEMU: AArch64 only.
- No KVM assumption and no Root dependency.
- No graphical desktop in the first release.
- Required workloads: shell, OpenCode CLI, GrokBuild TUI, Freehand tooling, Git, Python, Node.js, compilation toolchains, stable networking, long-running processes, multiple instances.

## PRoot

- Lightweight, fast startup, low resource usage.
- Uses the Android host kernel.
- Must not be presented as kernel isolation or a full VM.
- Current implementation state: PRoot sources vendored, NDK build available, Alpine rootfs download and verification implemented.
- Current blocker: loader/seccomp compatibility requires further work.

## QEMU TCG

- Full guest Linux kernel with TCG system emulation.
- Self-compile a controlled minimal QEMU with NDK, using Termux patches and build scripts as reference only.
- Default: 2 vCPU / 1.5 GB, user-expandable.
- Multi-vCPU + automatic MTTCG is the default strategy.
- UI must report `MTTCG: enabled / fallback single-thread / unavailable`.
- Disk: dynamic qcow2.
- File exchange: 9p / virtfs sharing `/sdcard`.
- Snapshot: powered-off snapshots only in the first release.
- Heavy QEMU builds must use low parallelism and serial linking.

## Runtime Abstraction Layer

Upper layers must depend on a runtime-neutral API:

- lifecycle: prepare, start, stop, pause, resume
- terminal: PTY endpoint
- network: user networking, host forwarding, route table
- files: projection and 9p sharing
- resources: CPU, memory, process, disk
- snapshots: powered-off snapshot manifests

AIDL DTOs, Room entities and UI screens must expose runtime type and capabilities explicitly.

## Shared Agent configuration

- App-private shared ConfigStore is the source of truth.
- Instance-local configuration is a projection of the shared store.
- Provider profiles, Agent sessions, config templates and credential references are shared.
- Plaintext credentials never enter Room, DataStore, AIDL string fields or logs.

## Engine strategy

- GrokBuild and OpenCode must be compiled from source in the first release.
- Avoid assumptions about prebuilt musl/glibc compatibility.
- Freehand is confirmed as `https://github.com/microsoft/FreeHand` (MIT, Python 3.10+, `freehand-ai`).
- Freehand installs from source via `pip install --no-cache-dir git+https://github.com/microsoft/FreeHand`.
- Freehand has no sandbox; it must run inside a PRoot or QEMU instance boundary, and its `~/.freehand/auth.json` credentials need protection in snapshots.
- Engine records must include source reference, commit/tag, build script, dependencies, artifact path and runtime compatibility.

## SSH and instance networking

- All instances can connect to all instances: PRoot↔PRoot, QEMU↔QEMU, PRoot↔QEMU.
- App manages a unified SSH route table.
- Authentication uses one App-managed key pair plus per-instance authorization.
- PRoot instances use loopback ports assigned by Runtime Manager.
- QEMU instances use user-mode networking and hostfwd.
- Private keys stay in CredentialStore.

## Risks recorded

- `/sdcard` direct sharing has a coarse permission boundary; `Android/data` and `Android/obb` remain restricted.
- Android 17 16 KB page-size alignment is mandatory for every native ELF.
- QEMU MTTCG on the target device remains unverified.
- GPL-2.0 obligations must be reviewed before any distribution beyond local use.
- QEMU build requires a reboot-safe machine with sufficient free memory.
