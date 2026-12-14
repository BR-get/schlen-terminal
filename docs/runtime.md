# Runtime

## Status

Design skeleton. Runtime risk depends on device validation.

## Delivery model

- Initial APK stays below 0.5 GB.
- APK contains a minimal PRoot entry in `nativeLibraryDir`.
- Rootfs, Agent engines, plugins, and configuration are downloaded or imported after entering the app.
- Both official source download and user import are supported.
- Alpine official minirootfs is the default first-run source; users may change the source.
- Downloads require version binding, signature or hash verification, atomic replacement, retry, and rollback.

## Android execution constraints

- Android W^X / SELinux blocks `execve` on files in app-private `app_data_file`.
- `nativeLibraryDir` files labeled `apk_data_file` are executable.
- PRoot upstream reads `PROOT_LOADER`; it substitutes the guest execution proxy. It does not make arbitrary app-data ELF files executable.
- The first verifiable path is therefore an APK-built minimal PRoot entry plus downloaded data and guest programs.
- A bare ELF loader that executes downloaded PRoot bodies remains a research option, not the first deliverable.

## Rootfs and instances

- Rootfs defaults to app-private storage.
- `/sdcard` is for user data, import/export, and SAF-granted trees.
- Each instance owns its rootfs, configuration, working directory, environment variables, and lifecycle.
- Multiple distributions and multiple independent instances are supported.
- Each container has isolated `/tmp`, cache, socket, and lock paths.
- PRoot `-R`/`-S` recommended binds are a reference only; final bind sets must be explicitly selected.

## PTY and terminal

- PTY backend uses JNI with `/dev/ptmx`, `grantpt`, `unlockpt`, `ptsname_r`, `setsid`, and `TIOCSWINSZ`.
- Terminal core is `vtfx`.
- TUI and CLI agents must run in a real PTY.

## First runtime validation target

1. `:runtime` service starts.
2. Alpine minirootfs is downloaded and verified.
3. Minimal PRoot entry starts inside `:runtime`.
4. A real PTY opens with `/bin/sh`.
5. `vtfx` displays shell output and sends input through AIDL.

## Open issues

- Validate PRoot behavior on Redmi Turbo 4 Pro / HyperOS / Android 17.
- Determine whether Grok Build and OpenCode ARM64 binaries run inside Alpine PRoot on this device.
- Define download manifest format and source policy.
- Define instance migration snapshot format.
