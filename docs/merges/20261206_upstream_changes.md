# Upstream merge — 2026-12-06

Merged `dessalines/thumb-key` upstream into the fork (`main`).

- Range: `0645e3fe..9b3b39b3` (12 commits)
- Upstream target: `9b3b39b3`
- Resulting app version: kept the fork's `5.1.22` / version code `192`; upstream's `6.0.0` bump was not adopted.
- The merge remains staged for review and uncommitted; the watcher will create the merge commit.

## Incoming commits

- `9b3b39b3` — Add English/Slovenian Hyper layout.
- `1c195028` — Update Swedish translations.
- `128c72a0`, `63e56766`, `c77fcf8f`, `21898ed3`, `c831c1f4`, `12294fdd` — Update Kotlin, Compose, and KSP plugin/dependency versions.
- `73d18a20` — Update the Prettier CI image to `v3.10.2`.
- `ae949a17` — Bump the upstream app version; retained the fork's version instead.
- `08dde12d` — Disable default system interaction sounds for keyboard keys.
- `f7d108eb` — Add emoji and clipboard search.

## Meaningful upstream changes

- Added the English/Slovenian Hyper keyboard and registered it in the fork's layout list.
- Updated Kotlin serialization, Kotlin reflection, the Compose plugin and BOM, KSP, and Compose runtime-livedata.
- Added Swedish labels for emoji and clipboard search.
- The fork already contains equivalent emoji/clipboard search and the keyboard sound fix, so those behaviors remain in the fork's existing split components.
- Kept the fork's app version and code rather than taking the upstream version bump.

## Conflicts resolved

- `IMEService.kt`: retained the fork's lifecycle and Summera integration, plus its existing redirected search input and Back handling.
- `db/ClipboardRepository.kt`: retained transcript storage and the fork's existing timestamp handling.
- `ui/components/keyboard/ClipboardHistoryScreen.kt`, `KeyboardScreen.kt`, `KeyboardSearch.kt`, `SketchScreen.kt`, and `utils/KeyboardFieldConnection.kt`: retained the fork's modular screens and existing search/input-redirection implementation, which already provides the overlapping upstream search behavior.
- `ui/components/keyboard/KeyboardKey.kt`: retained the fork's existing `SoundEffectOnInteraction(enabled = false)` fix.
- `utils/KeyboardLayout.kt`: kept the fork's ordered layout registry and added `ENSKHyper` at the end.
- `app/build.gradle.kts`: kept the fork's version `5.1.22` / code `192` while retaining upstream dependency updates.

## Fork features checked intact

- `DETypeSplitBen` remains registered in `KeyboardLayout.kt`.
- Summera transcript storage remains in `ClipboardRepository.kt`.
- The fork's split search components remain present, and the incoming `ENSKHyper` definition is registered.

## Verification

- No tests or code analysis were run in this implementation phase; the watcher runs those as separate phases.
- Conflict markers are absent. Review the staged merge with `git diff --cached` before the watcher creates the merge commit.
- The manual keyboard check requires a physical device: select the new English/Slovenian Hyper layout and check typing, then check the existing fork-specific layouts and search.
