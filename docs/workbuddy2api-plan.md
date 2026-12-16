# WorkBuddy2API-Hub 专项计划

## Status

2026-12-17 update: initial fork changes are implemented on `BR-get/workbuddy2api-hub` branch `schlen/main` commit `b490ade` (upstream baseline `e0518b73` / v2.6.1):

- Added pure `wb_prompt_hook.py` with default system-only `Grok -> assit` word-boundary rule, instance/client/key/model filters, exact/regex/word-boundary matching, priority, stop, dry-run and secret-free audit metadata.
- Wired hook calls into `wb_proxy.py` after normalized message body creation for `/v1/chat/completions`, `/v1/responses`, and `/v1/messages`.
- Added `tests/_test_prompt_hook.py` (7 tests passed) and reran existing prompt tests (`_test_prompt_modes.py`: 19 passed, `_test_global_prompt.py`: 10 passed).
- No login/upstream validation has been performed yet; dashboard editor, route table enforcement and snapshot credential policy remain.

Original design and implementation plan follows.

## Confirmed implementation choices

- Fork and minimally patch the upstream repository at a pinned commit.
- System prompt hook is enabled by default with `Grok -> assit`.
- User prompt hook is disabled by default and enabled only for a specific instance.
- Multiple instances use one shared API key plus a source-instance header to select prompt and routing profiles. This trades per-key audit granularity for simpler instance routing.

## Goal

Modify or fork `niyouqianma/workbuddy2api-hub` so that:

1. Multiple Linux instances can connect to one gateway service in a controlled way.
2. Agent-provided system prompts and user prompts can be hooked and rewritten before upstream forwarding.
3. Identity terms that WorkBuddy rejects in system prompts, especially `Grok`, are rewritten to safe terms such as `assit`.
4. Provider/Model switching, plugin state, health, credentials, and instance routing use one shared model.

Confirmed user fact: WorkBuddy does not allow `Grok` to appear in the system prompt.

## Verified upstream facts

Source repository: https://github.com/niyouqianma/workbuddy2api-hub

Static review of commit `e0518b73` found:

- Existing system prompt handling:
  - `wb_prompt.py:65/75/90`: `rewrite`, `append`, `apply_mode`.
  - `wb_proxy.py:18455`: `apply_prompt_mode`.
  - `wb_proxy.py:18606-18608`: applied inside `build_upstream_body()`.
  - `wb_settings.py:2858/2895`: `settings.json.prompt = {mode, file, text}`.
  - Dashboard prompt settings near `dashboard.html:12763-12777` and `26971-26977`.
- Existing identity sanitization:
  - `wb_proxy.py:16229-16350`: regex-based identity rewrite.
  - `wb_proxy.py:16529`: `sanitize_text`.
  - `wb_proxy.py:16658`: `sanitize_messages`.
  - Current coverage: system/developer/assistant. User and tool messages are not rewritten by that path.
- Existing model alias handling:
  - `wb_proxy.py:1415`: `_apply_model_aliases`.
  - `wb_proxy.py:1479`: `_apply_claude_model_alias`.
  - `wb_client_aliases.py:69/202`: alias parsing.
- Request chains:
  - `do_POST:33667` -> auth -> payload -> web model detection -> model alias -> dispatch.
  - Chat: `_dispatch_chat_post:34106` -> model resolution -> body build -> `open_cross_upstream:34173`.
  - Responses: `_handle_responses:33023` -> `responses_to_chat:33053` -> `open_cross_upstream:33097`.
  - Messages: `_handle_messages:33437` -> `messages_to_chat:33449` -> `open_cross_upstream:33494`.
- Per-instance runtime arguments exist:
  - Custom port and accounts directory near `wb_proxy.py:35056/35069`.
- Web gateway injection points:
  - `wb_webgateway/__init__.py:158`.
  - `wb_webgateway/protocols/anthropic.py:96/137`.

## Prompt hook design

### Scope

Add a new module `wb_prompt_hook.py` with a pure function that accepts:

- request context: API key id, client type, source instance, realm, original model
- request messages in normalized chat format
- rule set from settings

It returns:

- rewritten messages
- applied rule ids
- audit metadata, with secrets removed

Rules must support:

- target message role: system, developer, assistant, user, tool
- source instance or client filter
- key filter
- model filter
- exact, regex, and token-boundary matching
- replacement text
- precedence and stop flag
- dry-run mode

### Hook points

Use normalized chat-message hook points immediately before upstream forwarding:

- chat: after `build_upstream_body()` result is prepared near `wb_proxy.py:34148`
- responses: after `responses_to_chat()` near `wb_proxy.py:33053`
- messages: after `messages_to_chat()` near `wb_proxy.py:33449`

A centralized call after `wb_proxy.py:18606` is possible but needs client context. The normalized-message hook points are the first implementation target.

### Grok identity rule

Initial shipped rule:

- role: `system`
- match: word-boundary `Grok`
- replacement: `assit`
- log: rule id, role, count only
- preserve original model ID for routing and response display

Also apply a safer rule to developer/system-adjacent text only if tests show WorkBuddy rejects those roles too. User prompts require explicit opt-in per instance because they contain arbitrary user content.

## Multi-instance network design

### Service topology

- One gateway instance may be shared by multiple Linux instances.
- Each Linux instance receives a unique API key and route identity.
- Gateway binds to loopback or an Android-internal address; public binding is disabled by default.
- The route table maps:
  - source instance id from a trusted source-instance header
  - shared API key id
  - allowed realms
  - model allowlist
  - prompt rule profile
  - plugin health state
- Source header rules:
  - the runtime assigns the header; Linux instances must not be able to choose another instance identity
  - missing or unknown source header uses a restricted default profile
  - the header never carries credentials

### Android / PRoot constraints

- Do not assume Linux namespaces, bridges, or root-level iptables.
- First approach: host-loopback ports plus route identity by API key and source binding.
- Each gateway can use independent `--port` and `--accounts-dir`.
- A local reverse proxy or route registry may map stable names such as `http://wb-hub:8788/v1` to the actual loopback port.
- Agent and runtime do not receive credentials directly from logs or UI text; credentials are stored in plugin-private data.

### Required validations

- Multiple instances can connect concurrently through the gateway.
- Streaming and non-streaming requests remain correct.
- `/health` reports usable state.
- Per-key realm, model, and account allowlists still apply.
- Prompt rules apply per source instance and per key.
- No prompt rule can modify model routing fields.

## Credential and snapshot policy

- `accounts/` contains plaintext credentials and API keys.
- Snapshot and export must encrypt or explicitly mask these files.
- Audit logs store rule id, role, and match count; never store raw prompt bodies by default.
- Import validates manifest, signature, and hashes before replacing data.

## Implementation tasks

1. Fork or vendor the upstream repository at a pinned commit.
2. Add `wb_prompt_hook.py` and unit tests for exact, regex, role-filtered, key-filtered, and dry-run rules.
3. Extend `settings.json.prompt` schema with rule profiles; preserve old `{mode,file,text}` behavior.
4. Add hook calls at the three normalized-message points.
5. Add dashboard editor for prompt hook rules.
6. Add per-instance profile selection through API key or source header.
7. Add route table tests for multiple instances sharing one gateway.
8. Add snapshot encryption/masking for `accounts/`.
9. Run instrumented tests on the target device only after explicit approval.

## Acceptance criteria

- System prompt containing `Grok` is rewritten to `assit` before upstream forwarding.
- Original model ID remains available for routing and response display.
- User prompt rewriting is off by default and works only when explicitly enabled.
- Existing prompt modes still work.
- Existing API key, model allowlist, realm binding, account allowlist, and usage accounting still work.
- Multiple Linux instances can use one gateway without cross-using credentials or rule profiles.
- No credentials or raw prompt bodies appear in ordinary logs.

## Remaining engineering questions

- Stable internal network address implementation on Android without root.
- Where to store encrypted credentials and how to unlock them.
- Exact header name and how the runtime prevents instance identity spoofing.
- Audit strategy when all instances share one API key.
- Whether the source header survives all three protocol converters.
