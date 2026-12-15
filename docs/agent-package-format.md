# Shared Agent Package Format

## Identity

Package key: `<name>-<version>-<architecture>-<libc>-<distro-family>`

Example: `freehand-1.0.0-aarch64-musl-alpine.tar.zst`

The same package must be installable into PRoot Alpine rootfs and QEMU Alpine qcow2.

## Layout

```text
<package>/
├── manifest.json
├── payload/
│   ├── bin/              # executables or launch wrappers
│   ├── python/           # optional Python wheels / site-packages overlay
│   ├── lib/              # optional shared libraries
│   └── share/
├── config/
│   ├── templates/        # non-destructive config templates
│   └── prompt-layers/    # append-only runtime context prompts
├── licenses/
└── checksums.sha256
```

## Manifest

Minimum fields:

- `schemaVersion`
- `id`
- `version`
- `architecture` (`aarch64`)
- `libc` (`musl`)
- `distroFamily` (`alpine`)
- `runtimeTargets` (`["PROOT", "QEMU_TCG"]`)
- `artifact`
- `sha256`
- `source.repository`
- `source.commit`
- `buildCommand`
- `installStrategy`
- `configProjection`
- `promptLayerIds`
- `license`

## Installation rules

- Verify SHA256 and manifest signature/hash before installing.
- PRoot: install into App-private rootfs under `/opt/schlen/packages/<id>/`.
- QEMU: install into Alpine qcow2 under `/opt/schlen/packages/<id>/`.
- Do not overwrite upstream Agent files silently; install package payload under its own path and create launcher wrappers.
- ConfigStore projects config files into the Agent's expected paths.
- Runtime context prompt layers are append-only and never rewrite original system/user prompts.
- Credentials are references or encrypted payloads only, never plaintext in package/manifest.

## Freehand package strategy

- Build a pure Python wheel from source via `pip wheel --no-deps .`.
- Collect dependency wheels for `musllinux` aarch64 when needed.
- Keep Freehand source code unchanged; create wrapper only under `payload/bin/`.
- Append runtime context using supported `AGENTS.md`/config hooks.
- Preserve Freehand features: agents/subagents, workspaces, sessions, MCP, auth/providers, gateway.

## OpenCode / GrokBuild

- All three engines share the same manifest schema and runtime targets.
- Build scripts must pin source commits and record exact build commands.
- Build on a remote builder; do not compile inside QEMU guest for final packages.
- Runtime-specific differences stay in adapter config only.
