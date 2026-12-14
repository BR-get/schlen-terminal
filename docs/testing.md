# Testing

## Status

Design skeleton.

## Target device

- Redmi Turbo 4 Pro, serial `519dbac8` for authorized testing.
- Verified device facts:
  - Xiaomi `25053RT47C`, codename `onyx`
  - SoC property `SM8735`
  - ARM64 / `arm64-v8a`
  - Android 17 / API 37
  - Kernel `6.6.118-android15-8-g0908354dac1b-ab16143355-4k`
  - SELinux Enforcing
  - 1280x2772, density 520
  - `/data` and `/storage/emulated` on 479G volume
- Device action policy: ask before every install, reboot, write, or device test.

## Test layers

- Host unit tests:
  - Room/DataStore model tests
  - AIDL contract tests
  - Provider adapter tests
  - plugin manifest and signature tests
  - snapshot manifest tests
- Compose UI tests:
  - navigation and all placeholder screens
  - permission guidance states
  - terminal IME contract smoke tests
- Instrumented tests on `519dbac8` only after explicit approval:
  - PTY creation, resize, input, output
  - PRoot minimal entry startup
  - Alpine download and verification
  - Foreground service survival when screen closes
  - Shizuku detection, authorization, capability failures
  - SAF import/export
  - WorkBuddy2API-Hub plugin health and cross-instance HTTP route
- Agent tests:
  - Grok Build install/start/config path
  - OpenCode install/start/config path
  - Provider switch with restart-required and hot-capable flags
  - Agent session migration between instances

## First milestone acceptance

The first milestone is full UI skeleton plus core data model:

- all intended pages exist as explicit placeholders
- Room/DataStore schema compiles and has tests
- AIDL interface stub compiles
- no capability is presented as implemented before its test passes
- host build and static checks pass

## Open issues

- Device-specific HyperOS background behavior.
- WorkBuddy2API-Hub runtime behavior on Alpine PRoot.
- Shizuku `UserService` availability and special-directory behavior.
- Snapshot consistency under running services.
