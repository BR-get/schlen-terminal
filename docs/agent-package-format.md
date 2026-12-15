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

- Build script: `tools/agent-packages/build_freehand_package.sh`.
- Build a pure Python wheel from source via `pip wheel --no-deps .`.
- Collect dependency wheels for `musllinux` aarch64 when needed.
- Base runtime dependency wheel set: `prompt_toolkit`, `rich`, `pillow` and their pure dependencies.
- `anthropic` SDK is optional for DeepSeek/OpenAI-compatible providers; its `jiter` musllinux aarch64 wheel is pending, so it is not required for the base package.
- Keep Freehand source code unchanged; create wrapper only under `payload/bin/`.
- Append runtime context using supported `AGENTS.md`/config hooks (`~/.freehand/AGENTS.md`).
- Preserve Freehand features: agents/subagents, workspaces, sessions, MCP, auth/providers, gateway.
- Verified package: `prebuilt/agent-packages/freehand-0.1.5-aarch64-musl-alpine.tar.zst`.
  - SHA256: `bd410a1f76a272f6e8e57db751800844167c6fa9fb795ebe4edf59df797c43a6`
  - Dual-runtime verified on `519dbac8` in both QEMU Alpine and PRoot Alpine: checksum, wheel install, `/usr/local/bin/freehand --help`, single prompt-layer append, and a minimal DeepSeek `deepseek-chat` call via `openai-chat`.
- Target rootfs must provide `python3` + pip before `install.sh`; PRoot Alpine installs `python3 py3-pip zstd` via `apk`, QEMU Alpine already has them.
- PRoot adapter sets `HOME=/root`, `USER/LOGNAME=root`, and `PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin`; rootfs init ensures `/etc/resolv.conf` (`1.1.1.1`, `8.8.8.8` when missing).

## OpenCode

- Build script: `tools/agent-packages/build_opencode_package.sh`.
- Upstream: `https://github.com/anomalyco/opencode` (formerly `sst/opencode`), MIT, version `2.5.1`.
- Pinned commit: `216c0dd36820fe4b43cb978fe9ae2ad36192d111` (`dev`).
- Toolchain: Bun `1.4.4`; upstream `packages/cli` build with `OPENCODE_TARGET=linux-arm64-musl` and `--skip-web-ui`.
- Output artifact: `dist/cli-linux-arm64-musl/bin/opencode`, installed as `/usr/local/bin/opencode` wrapper plus `opencode2` symlink.
- Prompt layer uses OpenCode's global instructions file: `~/.config/opencode/AGENTS.md`.
- Status: script syntax-checked only; package not built or validated on device yet.

## GrokBuild

- Build script: `tools/agent-packages/build_grokbuild_package.sh`.
- Upstream: `https://github.com/xai-org/grok-build`, Apache-2.0, version `1.0.45`.
- Pinned commit: `2bdd1d6a6369de0e8c68132ea4539e9abd9e14a8` (`main`).
- Toolchain: Rust `1.94.0` with `aarch64-unknown-linux-musl` target; upstream supports this target in `.cargo/config.toml`.
- Build: `cargo build --locked --release --target aarch64-unknown-linux-musl -p xai-grok-pager-bin`, using `aarch64-linux-musl-gcc` or `cargo zigbuild`; `protoc` 29.3 is downloaded or supplied via `PROTOC`.
- Output artifact: `target/aarch64-unknown-linux-musl/release/xai-grok-pager`, installed as `/usr/local/bin/grok`.
- Prompt layer uses Grok Build's always-scanned home rules directory: `~/.grok/rules/schlen-runtime-context.md`.
- Status: script syntax-checked only; package not built or validated on device yet.

## Common package rules

- All engines share the same manifest schema and runtime targets.
- Build scripts pin source commits and record exact build commands.
- Build on a remote builder; do not compile inside QEMU guest for final packages.
- Runtime-specific differences stay in adapter config only.
