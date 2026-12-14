# Architecture

## Status

Design skeleton. All decisions in this file are traced to `Schlen_Terminal.md` section 7.

## Process model

- Main UI process: Jetpack Compose screens, navigation, Room/DataStore clients, AIDL clients.
- `:runtime` process: foreground service, PRoot/PTY sessions, instance state, downloads, Agent sessions, plugin host, snapshot workers.
- `:runtime` is declared with `android:process` on the service component.
- Closing a terminal screen only detaches the UI view; it does not end an instance or session.

## IPC

- UI and `:runtime` communicate through AIDL/Binder.
- AIDL responsibilities:
  - instance create/start/stop/delete/migrate
  - session create/attach/detach/end
  - PTY input/output stream callbacks
  - instance, process, resource, and download status events
  - Agent, Provider, plugin, permission, and snapshot commands
- UI must not write instance metadata directly. Room and DataStore are written primarily by `:runtime`; UI observes through AIDL events and queries.

## Foreground service

- Long-running instances and tasks are owned by a foreground service in `:runtime`.
- A persistent notification reports running sessions, downloads, snapshots, and stop actions.
- Android background limits are real constraints. The design must provide status, recovery, and restart flows; it must not promise permanent survival.
- Battery optimization, autostart, and HyperOS behavior require device testing before final behavior is fixed.

## Permissions and Shizuku

- Ordinary storage uses Android media permissions and SAF.
- Shizuku Bridge is integrated in the first release with separate capabilities:
  - read
  - write
  - shell
  - special directory access
- Each capability needs explicit authorization and failure fallback.
- Shizuku authorization is never displayed as root.
- Optional guided setup: detect, explain, jump to install/authorization; ordinary file access remains usable when unavailable.

## Terminal

- Compose native renderer is the first implementation.
- `vtfx` is the selected terminal core, with its Maven/API stability risk tracked explicitly.
- Web Renderer remains a future extension point.

## Open issues

- Validate HyperOS foreground service and battery behavior on `519dbac8`.
- Fix `vtfx` integration method and pinned source version.
- Define AIDL interface files and stable event models.
