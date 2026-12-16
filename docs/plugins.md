# Plugins

## Status

2026-12-17 update: plugin manifest model and discovery are implemented; wb-proxy now runs as a self-describing plugin rather than app-hardcoded logic:

- `BR-get/workbuddy2api-hub` `schlen/main` `f55c653`: added `schlen-plugin.json`, `wb_schlen_plugin.py`, `wb_schlen_panel.html`.
  - `SCHLEN_PLUGIN_MODE=1` serves a password-free lightweight WebView page at `/manage`; upstream large dashboard, panel-password gate, backup/settings/external management APIs return 404.
  - Allowed routes in plugin mode: `/v1/*`, `/mcp`, `/health`, `/healthz`, `/realm`, `/models`, OAuth callbacks, `/schlen/status`, `/manage`/`/`.
  - Prompt hook layer remains active for chat/responses/messages.
- `schlen-agent` `plugin-api`/`plugin-host`: `PluginManifest` + `PluginRepository` scan bundled `assets/plugins/<id>/schlen-plugin.json` and installed `files/plugins/<id>/schlen-plugin.json`; capabilities, runtime and WebView management endpoint are manifest-driven.
- ST app “插件” page lists discovered plugins and opens a generic Compose `AndroidView(WebView)` dialog for manifest-declared management URLs; wb-proxy manifest is shipped only as a descriptor asset, no wb-proxy logic is compiled into ST.
- Runtime staging verified (2026-12-17, device 519dbac8): default PRoot instance `files/instances/default` provides Python 3.14.11 with ssl; wb-proxy plugin package (79 files: root `.py` modules, `wb_webgateway`, assets/catalog/pricing/usage/wrt, plugin manifest/panel/LICENSE; `accounts/` excluded) is staged to `files/plugins/wb-proxy/` and PRoot `/opt/schlen/plugins/wb-proxy/`; `python3 wb_proxy.py --help` inside PRoot succeeds.
- Manual plugin-mode check: with `SCHLEN_PLUGIN_MODE=1` and PRoot `wb_proxy.py --host 127.0.0.1 --port 8788`, `/health` returns 200, `/manage` returns 200 (lightweight Chinese panel), `/dashboard` returns 404, `/v1/models` returns 200.
- Managed lifecycle verified in ST `:runtime`: `PluginServiceManager` starts the plugin through `nativeLibraryDir/libproot.so` on default PRoot, waits for `/health` healthy and updates Provider Registry; AIDL `startPlugin`/`stopPlugin`/`getPluginRuntimeStatus` wired; plugin page shows start/stop buttons and runtime state; full-screen Compose WebView renders `/manage` (title `wb-proxy · Schlen Plugin`, health 正常); stop returns UI to stopped and closes HTTP port.
- Resource note: remote node stays off; lightweight ST Gradle build/install has been done for plugin manifest/authorization/Provider Registry verification; native rebuild remains paused.

First plugin target remains `niyouqianma/workbuddy2api-hub`.

## First plugin target

Repository: https://github.com/niyouqianma/workbuddy2api-hub

Verified from the repository:

- Python 3.9+ gateway exposing OpenAI-compatible endpoints.
- Default API base URL: `http://127.0.0.1:8788/v1`.
- LAN mode binds `0.0.0.0`; local mode binds `127.0.0.1`.
- `/health` endpoint exists.
- `/v1/models`, `/v1/chat/completions`, `/v1/responses`, and `/v1/messages` are exposed.
- Credentials live in `accounts/` as plaintext JSON; usage ledger lives in `usage/`.
- Settings live in `accounts/settings.json`, including API keys, realm bindings, model allowlists, account allowlists, and web gateway config.
- The project is MIT licensed.
- README warns that upstream enforcement against unofficial clients tightened on 2026-10-23 and availability is not guaranteed.

This plugin is an API gateway. It belongs to both the plugin lifecycle and the Provider/Model routing layer.

## Plugin model

- First release uses App-side Kotlin dynamic loading.
- Plugin packages require signature verification, version binding, and read-only loading.
- Android 14+ requires dynamically loaded DEX/JAR/APK files to be read-only; integrity verification is mandatory before loading.
- Plugin API exposes stable interfaces; plugins do not receive raw application context.
- Capabilities are explicitly authorized:
  - network
  - filesystem
  - shizuku
  - agent-ipc
  - instance-network
  - provider-registry

## WorkBuddy2API-Hub integration

- The gateway should run as a plugin-managed Linux service inside a dedicated instance or service container.
- Other instances reach it through an internal network alias, for example `http://wb-hub:8788/v1`.
- UI and Provider Registry subscribe to the same plugin state. A Provider switch writes:
  - base URL
  - API key reference
  - model allowlist
  - realm binding
  - health state
  - restart requirement
- Multiple instances must use a shared route table so Grok Build, OpenCode, and other agents can consume the same gateway consistently.
- Credentials stay in plugin-private `accounts/`; global snapshots must mask or explicitly encrypt credential files.
- Backup includes plugin config and usage data; restore must validate signature, manifest, and hashes.
- Public exposure is disabled by default. LAN/internal binding is explicit and audited.

## Instance networking

- Instances need controlled network connectivity for this plugin to work.
- Required flows:
  - other instances to gateway HTTP port
  - gateway to upstream provider endpoints
  - UI to gateway health/config APIs through `:runtime`
- PRoot uses the host kernel network stack, so implementation must validate Android app process socket and bind behavior on the target device.
- Avoid assuming Linux namespaces, bridges, or real container networking exist. Prefer host-loopback ports plus an internal route registry unless device testing proves otherwise.

## Detailed plan

See `docs/workbuddy2api-plan.md` for the prompt hook, multi-instance route table, and implementation acceptance criteria. Confirmed route identity is one shared API key plus a trusted source-instance header; system prompt rewriting is default-on and user prompt rewriting is default-off.

## Open issues

- Determine whether to run `wb_proxy` under Python in Alpine PRoot or port the gateway wrapper to a native service.
- Verify Python 3.9+ installation and uTLS bridge behavior on ARM64 Alpine PRoot.
- Define plugin API version and signed package format.
- Define internal network alias implementation on Android without root.
- Decide credential encryption policy for snapshots and exports.
