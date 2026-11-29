# Upstream merge — 2026-11-29

Merged `dessalines/thumb-key` upstream into the fork (`main`).

- Range: `131ad5ab..0645e3fe` (9 commits)
- Upstream target: `0645e3fe`
- Resulting app version: unchanged from the fork
- The merge remains staged for review and uncommitted; the watcher will create the merge commit.

## Incoming commits

- `0645e3fe` — Send paired key down and up events for software keys.
- `3dc1da2f` — Capitalize a lone “i” after line breaks and opening punctuation.
- `2887d4f6` — Bound selection lookups and guard inactive selections.
- `5c38702c` — Exclude sensitive clipboard items and stop logging typed input.
- `9250a79e` — Add the Swedish translation update.
- `e13b34da`, `ba12ffe3` — Update Android Gradle plugins to 9.5.3.
- `4b47bd52` — Update Gradle to 9.9.3.
- `c95773dc` — Update arrow-kt to 2.3.0.1.

## Meaningful upstream changes

- Software key presses now send a complete down/up pair, improving behavior in remote desktops and emulators.
- Auto-capitalization now recognizes a lone “i” after line breaks and opening punctuation.
- Selection reads are bounded, inactive selections are ignored, and selection endpoints are clamped to the text length.
- Sensitive clipboard entries are skipped and logs no longer contain typed text or raw key events.
- Updated the Swedish translation and dependency versions listed above.

## Conflicts resolved

- Kept the fork's split versions of `AvroTextProcessor.kt`, `KoreanTextProcessor.kt`, `KeyboardKey.kt`, `utils/Types.kt`, and `utils/Utils.kt`; re-applied upstream behavior in the fork's corresponding files.
- Added `utils/KeyEvents.kt` for the shared paired key-event helper and `SelectionTest.kt` for selection bounds.

## Fork features verified intact

- `DETypeSplitBen` remains registered in `KeyboardLayout.kt`.
- The Abbreviations screen remains present.
- The keyboard screen has no direct `KeyboardKey(` call sites; no fork buffer argument was dropped there.

## Verification

- The focused `SelectionTest` Gradle command reached Gradle distribution download and task-graph setup, then the execution tool yielded at 30 seconds before test compilation. The process was stopped; no test result was obtained. The watcher analysis phase should run it with the full configured time budget.
- Conflict markers were absent, and remaining raw `sendKeyEvent` calls are inside `KeyEvents.kt` plus the `KeyboardFieldConnection` override.
- The manual keyboard, auto-capitalization, and sensitive clipboard checks remain for the human.
