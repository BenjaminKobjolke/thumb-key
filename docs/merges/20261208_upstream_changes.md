# Upstream merge — 2026-12-08

Merged `dessalines/thumb-key` upstream into the fork (`main`).

- Range: `9b3b39b3..bc198ad3` (3 commits)
- Upstream target: `bc198ad3`
- Resulting app version: kept the fork's `5.1.22` / version code `192`; no incoming version bump.
- The merge remains staged for review and uncommitted; the watcher will create the merge commit.

## Incoming commits

- `bc198ad3` — Show typed text on watches with the fullscreen editor (#2103).
- `70b2fb82` — Make `NormalizeLastKey` available in key-modification YAML configs (#2119).
- `aa7b22a6` — Disable auto-shift on the Toki Pona sitelen emoji layout (#2132).

## Meaningful upstream changes

- Watch devices now show typed text in the fullscreen editor, hide the accessory action button on round screens when the return key can handle it, and treat opening the keyboard as explicit input.
- Key-modification YAML can select `NormalizeLastKey` with the required `text`, including on long-press actions. The fork's split serialization and modification files retain their existing structure.
- The Toki Pona sitelen emoji layout disables auto-shift.

## Conflicts resolved

- `app/src/main/java/com/dessalines/thumbkey/IMEService.kt`: combined watch fullscreen behavior with the fork's floating-window fullscreen guard; retained cursor tracking and added upstream's watch accessory-action handling. Removed upstream imports made unnecessary by the fork's extracted floating-window implementation.
- `app/src/main/java/com/dessalines/thumbkey/utils/KeyboardModificationService.kt` and `app/src/main/java/com/dessalines/thumbkey/utils/KeyboardModificationSerializables.kt`: integrated `NormalizeLastKey` into the fork's existing serialized key-action enum, key construction, and long-press handling rather than reintroducing upstream's duplicate modification helpers.
- `README.md` and `app/src/main/java/com/dessalines/thumbkey/keyboards/TOKSitelenThumbKeyEmoji.kt` merged without conflicts.

## Fork features checked intact

- `DETypeSplitBen` remains registered.
- The abbreviations screen, singleton manager, and abbreviation-buffer setting remain present and wired through keyboard actions.
- Clipboard and hide-letter callbacks remain wired through the keyboard components.
- Fork version identity, Summera integration, search components, and project tooling remain in place.

## Verification

- No tests or code analysis were run in this implementation phase; the watcher runs verification as separate phases.
- `git diff --cached --check` passed, no unresolved conflicts or conflict markers remain, and the merge remains open and staged. Review with `git diff --cached` before the watcher creates the merge commit.
