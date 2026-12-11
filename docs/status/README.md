# Status files – rules for parallel chats

Several Claude chats work on MavenMC at the same time (owner decision 2026-12-02: one chat per True mod, plus the
main chat for roadmap phases and cross-mod topics). These rules keep them from overwriting each other
(added 2026-12-05).

## One owner per area
- **Each mod belongs to exactly one chat.** Only that chat changes `minecraft/mods/<name>/`, its spec
  `docs/specs/TRUE_<NAME>.md` and its status file `docs/status/TRUE_<NAME>.md`.
- **Another mod needs a change?** Do not make it. Write the request into your own status file under
  "Requests to other chats" and tell the owner in one line, so he can pass it on. Mod-to-mod connections stay
  data-only or optional (see CLAUDE.md).
- **True Core (`minecraft/core`)** is changed by one chat at a time: before the first Core commit, push an entry in
  the lock table of `docs/PROJECT_STATUS.md` (chat/mod + date) and pull `main` again; if another chat already
  holds the lock, do other work instead of waiting (a lock older than 24 h without an open branch may be cleared by
  the main chat). Clear the entry with the push that brings the Core change into `main`. Core changes stay
  backward compatible and raise the Core version.
- The **main chat** owns `docs/PROJECT_STATUS.md` (apart from the lock table and one row per mod in the mod
  table), `docs/ROADMAP.md`, the phase files, CI workflows and the roadmap whiteboard –
  except that **each mod chat maintains its own mod's card on the whiteboard and its own line in the ROADMAP** (owner
  decision 2026-12-10). Read the board fresh before writing and never touch other cards.

## Shared files – small, additive edits only
`minecraft/settings.gradle.kts` (`include` lines), `minecraft/mods/modmenu/build.gradle.kts` (`localRuntime`
lines), the client game test matrix in `.github/workflows/build.yml` (one line per mod), `docs/ROADMAP.md`, `docs/decisions/README.md`: only add your own lines, never reorder or reformat.
ADR numbers: take the next free number from `main` right before pushing; if it is taken after a rebase, renumber
your ADR.

## Before every push to `main`
1. `git fetch origin main` and merge or rebase it into your branch (never force-push; push a rebased branch under a
   new name if needed), then push.
2. Start `tools/ci/wait.sh <commit>` in the background (event-driven, no own polling) and keep working meanwhile
   (`docs/guides/CI_AND_MERGE_WORKFLOW.md`).
3. When it is green: `tools/ci/merge-to-main.sh` (it refuses if `main` moved or CI is not green). The final
   handover to the owner happens only after this merge.
4. Update only your own status file (and your row in the mod table).

## In-game conflicts
Two mods can each be green alone and still clash in the game (e.g. two mixins on the same renderer). Before a
mod's visual check, run the combined client test (`.\gradlew.bat :mods:modmenu:runClient`, which loads all mods)
and mention any mixin target that another mod also uses in the status file.

## Status file template
```markdown
# True <Name> – status
_Owned by the True <Name> chat. Only that chat edits this file._

**Current:** <one or two lines>

## Requests to other chats
- (none)

## History
- YYYY-MM-DD: …
```
