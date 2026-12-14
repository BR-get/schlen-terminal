# Storage and Snapshot

## Status

Design skeleton.

## Metadata

- Room manages instances, sessions, engine records, plugin records, and provider records.
- DataStore manages lightweight settings and UI state.
- `:runtime` is the primary writer. UI reads and subscribes through AIDL.
- Backup and restore must preserve room schema versions and DataStore keys.

## File access

- Rootfs defaults to app-private storage.
- `/sdcard` is used for user data, import/export, and SAF-granted trees.
- Android 13+ media permissions: `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO`.
- Android 14+ partial media selection uses `READ_MEDIA_VISUAL_USER_SELECTED`.
- SAF `ACTION_OPEN_DOCUMENT_TREE` with `takePersistableUriPermission()` persists directory access as content URI permission.
- `MANAGE_EXTERNAL_STORAGE` has limited valid use cases and still cannot access many special directories.

## Shizuku

- First release integrates full capability set:
  - read
  - write
  - shell
  - special directory access
- Each capability has separate authorization and audit logging.
- Official APIs include `checkSelfPermission()`, `requestPermission()`, `addRequestPermissionResultListener()`, `ShizukuBinderWrapper`, `bindUserService()` / `UserServiceArgs`.
- `UserService` runs as UID 0 or UID 2000 and is not a normal Android app process; many Context APIs are unavailable there.
- Shizuku setup is optional guided onboarding. Ordinary file access works without it.
- Shizuku authorization is never displayed as root.

## Snapshot

- First release target is full-machine snapshot with:
  - instance-level snapshots
  - one global configuration snapshot
- Default storage is app-private directory.
- Export uses SAF-selected destination.
- Export package contains manifest, hashes, and version metadata.
- Import treats external path and metadata as untrusted.
- Restore validates manifest and hashes before atomic switch.
- Rootfs snapshot requires freeze strategy and consistency handling; final mechanism remains to be designed.
- Credential-bearing plugin data needs explicit encryption or masking policy before export.

## Open issues

- Freeze strategy for running instances.
- Snapshot directory layout and manifest format.
- Encryption format for credentials and API keys.
- HyperOS behavior for SAF and Shizuku special directories.
