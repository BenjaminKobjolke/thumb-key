# Upstream merge — 2026-12-10

Merged `dessalines/thumb-key` upstream into the fork (`main`).

- Range: `bc198ad3..0673a9ae` (3 commits)
- Upstream target: `0673a9aed5f777ae593589f00670d751d08ef499`
- Resulting app version: kept the fork's `5.1.22` / version code `192`; upstream's `6.1.0` bump was not adopted.
- The merge remains staged for review and uncommitted; the watcher will create the merge commit.

## Incoming commits

- `0673a9ae` — Bump the upstream version to 6.1.0.
- `7da35d64` — Make the emoji picker's search field smaller (#2133).
- `15f391ff` — Add Spanish translations for newer settings and search labels (#2134).

## Meaningful upstream changes

- Made the emoji picker's search field more compact, leaving more room for emoji keys.
- Updated upstream release notes and added Spanish labels for floating mode, search, keyboard opacity, key animation and swipe trail.
- No database, configuration, or persisted-data semantics changed in this incoming range.

## Conflicts resolved

- `app/build.gradle.kts`: kept the fork's version `5.1.22` / code `192` and retained its JUnit, Summera AI client, and browser dependencies.
- `app/src/main/java/com/dessalines/thumbkey/ui/components/keyboard/KeyboardScreen.kt`: retained the fork's refactored screen. Upstream's two compact-field call sites were in the pre-refactor file, so applied the behavior at the fork's `EmojiKeyboard` call site instead.
- `app/src/main/java/com/dessalines/thumbkey/ui/components/keyboard/KeyboardSearch.kt`: retained the fork's search state and split search implementation; added the optional compact entry-field setting and changed the reserved emoji search height to 36 dp.
- `app/src/main/java/com/dessalines/thumbkey/ui/components/keyboard/SketchScreen.kt`: retained the fork's split sketch components. Added the compact visual treatment to the shared `SearchField` in `SketchListRows.kt`, which is the implementation used by the fork's search entry field.

## Fork features checked intact

- Fork version identity, Summera dependencies, and split keyboard/search/sketch components remain in place.
- Clipboard search still uses the default full-height field; only the emoji picker opts into compact sizing.
- Upstream's Spanish strings and both release-note updates are included.

## Verification

- No tests or code analysis were run in this implementation phase; the watcher runs verification as separate phases.
- The merge is staged, uncommitted, and has no unresolved conflicts. Review with `git diff --cached` before the watcher creates the merge commit.
