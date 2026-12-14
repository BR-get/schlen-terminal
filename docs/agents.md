# Agents

## Status

Design skeleton using verified upstream configuration facts.

## First engines

- Grok Build TUI
- OpenCode CLI
- User open shell
- DeepSeek Harness is excluded from first release.

## Engine Registry

- App maintains an Engine Registry with name, version, install method, executable path, config paths, capability flags, and restart policy.
- First install model: built-in Registry plus container package-manager installation.
- Installation may use `apk`, official binary downloads, or scripts.
- Registry orchestrates upgrades and rollback.
- Users can add third-party CLI/TUI engines and custom scripts.

## Session model

- Agent sessions are top-level records.
- A session has a current Linux instance binding and may migrate to another instance.
- Migration requires a task snapshot, dependency check, credential reference check, working directory handling, environment handling, and failure rollback.
- Deleting an instance does not automatically delete the Agent session definition.
- Multiple Agent sessions run in parallel.
- All TUI/CLI sessions run in real PTYs.

## Provider and Model switching

- CC Switch integration is format-compatible rather than a UI port.
- Grok configuration facts:
  - `~/.grok/config.toml`
  - `~/.grok/auth.json`
  - `[models]`, `default`, `web_search`
  - custom provider fields include `base_url`, `api_key`, `env_key`, `api_backend`
- CC Switch Grok write behavior: replaces `models.default` and its own model table.
- OpenCode configuration facts:
  - `opencode.jsonc` / `opencode.json`
  - project and global config paths
  - fields named `provider` / `providers`
  - TUI flow uses `/connect` and `/models`
- Runtime switching policy:
  - capability flag says whether hot switch is supported
  - hot-capable engines apply immediately
  - restart-required engines prompt for confirmation
  - old session snapshot and config backup are preserved

## WorkBuddy gateway coupling

- WorkBuddy2API-Hub is not only a plugin. It is part of the Provider/Model routing layer.
- The gateway must expose per-instance and per-key prompt hook profiles so agent system prompts can satisfy WorkBuddy identity restrictions.
- Confirmed constraint: `Grok` may not appear in the WorkBuddy system prompt; rewrite it to `assit` before upstream forwarding. System prompt rewriting is default-on; user prompt rewriting is default-off and enabled per instance.
- See `docs/workbuddy2api-plan.md`.

## Open issues

- Verify Grok Build ARM64 binary behavior in Alpine PRoot.
- Verify OpenCode standalone binary on musl.
- Define migration manifest and credential reference format.
- Define per-engine hot-switch capability matrix after device testing.
