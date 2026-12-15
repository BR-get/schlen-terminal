# Agent Runtime Policy

## Status

Consolidated policy, 2026-12-15.

## Shared Agent packages

- PRoot and QEMU TCG share the same Linux userland Agent package.
- Package target key is Architecture + libc + distribution family, for example `aarch64-alpine-musl`.
- One package is installed into PRoot rootfs and QEMU Alpine qcow2; no separate PRoot-only or QEMU-only Agent binary variants.
- Runtime differences stay in the Runtime Adapter Layer:
  - PRoot: App-private rootfs, host kernel, loopback ports.
  - QEMU: qcow2 disk, guest kernel, user networking hostfwd.
- Each package contains:
  - executable/artifact payload
  - dependencies
  - manifest with architecture, libc, source commit and build command
  - SHA256 and license files
  - optional runtime config templates
- Terminal/Agent migration between containers must prefer the same package ID/version.

## Prompt adaptation

- Container/runtime context prompts are added as an append-only layer.
- Original Agent system prompts and user prompts remain untouched by default.
- Prompt layers use supported extension points where possible:
  - general Agent: appended system prompt / runtime context file
  - Freehand: non-invasive append through supported AGENTS.md/config mechanism; keep Freehand commands and behavior intact
- Provider-required identity rewrite rules (for example WorkBuddy system prompt `Grok -> assit`) remain explicit provider hooks and are logged separately from append-only runtime context.
- Prompt layers never embed secrets; credentials stay as references.

## FreeHand constraint

- Do not rewrite Freehand internals or replace its login/tool flow.
- Keep Freehand features: agents/subagents, workspaces, sessions, MCP, auth/providers, gateway.
- Only inject non-invasive runtime context through supported config/AGENTS.md hooks.

## Shizuku toggle

- The UI must expose an explicit Shizuku master switch, default OFF.
- When OFF:
  - no Shizuku server detection or binder calls
  - capabilities report unavailable/disabled
  - UI explains that Shizuku is off
- When ON:
  - detect installation/authorization
  - each capability (read/write/shell/specialDir) still requires separate authorization
- Shizuku remains optional and never equals Root.

## Shared configuration and migration

- App-private ConfigStore is the source of truth for Agent config and session index.
- Instance-local config is projected into the instance at known paths.
- Migration between PRoot/QEMU containers reuses the same package and projects config into the target instance.
