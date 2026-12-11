# Development, test, CI and merge workflow – rules for all chats (owner rule 2026-12-11)

**Goal:** less working time and fewer credits per task – never at the cost of quality, analysis, tests, compatibility
checks or security. The result and the owner's local visual-test routine stay exactly as before: at the final
handover every change is **fully checked, merged into `main` and ready for `git pull`**, with a concrete visual-test
checklist.

## Causes of the waiting time (analysis 2026-12-11)
1. **Own polling loops in the chats.** CI was awaited with `sleep 30` loops of up to 10 minutes (tool limit); on a
   timeout the loop was moved to the background or started again. Long silences, many tool calls, many credits.
2. **One long client test job.** `build.yml` started Minecraft ten times one after another: 12–17 minutes per push,
   growing with every mod.
3. **`main` moves often.** With up to ten chats, `main` usually moved while a branch's CI ran; every merge of `main`
   needed a complete new run before the fast-forward.
4. **Full CI for documentation.** Pushes touching only `docs/` or `*.md` ran the whole build and all game tests.
5. **Run lookup by branch.** "Newest run of the branch" can belong to another commit.
6. **No local Gradle build in the Claude workspace** (no package downloads): every typo cost a full CI round.
7. **Verbose output.** Whole CI logs and repeated status listings were read into the chat (credits).
8. **Locks without expiry.** A True Core lock left behind would block other chats.

## What changed
| Change | Where |
|--------|-------|
| Client game tests run as **parallel matrix jobs**, one per mod: wall time = slowest mod, not the sum. New mods add one matrix line. | `.github/workflows/build.yml` |
| **Documentation-only pushes** (`docs/**`, `**/*.md`) start no build; they may go into `main` without a run. | `build.yml` (`paths-ignore`), `tools/ci/merge-to-main.sh` |
| **Event-driven waiting:** `tools/ci/wait.sh <commit>` follows the exact commit's runs with `gh run watch` (GitHub streams the progress – no own loop), prints a 3-line result and, on failure, only the failing jobs' error lines. | `tools/ci/wait.sh` |
| **One-shot status** of an exact commit with links (0 green / 1 failed / 2 pending). | `tools/ci/status.sh` |
| **Safe fast-forward:** only if `main` is an ancestor and the exact commit is green (or the change is docs-only). | `tools/ci/merge-to-main.sh` |
| `concurrency: cancel-in-progress` per branch – an outdated run of the same branch is cancelled. | `build.yml` (already there) |
| Lock expiry and "do other work instead of waiting". | `docs/status/README.md` |

## Binding rules
**Waiting**
- No own `sleep`/polling loops and no repeated status queries. After a push start `tools/ci/wait.sh <commit>` **in the
  background** and continue with other work (docs, status file, next package, local checks); the session is notified
  when it ends. Run it in the foreground only when nothing else is left – it is one call, not a loop.
- CI results always belong to the exact commit (`head_sha`). Pending is never reported as green.

**Quality stays**
- Nothing reaches `main` with a failed or pending required check (`tools/ci/merge-to-main.sh`). Docs-only changes are
  the only exception, because no build or test reads them.
- **Final handover = done:** the change is green, merged into `main` and pullable; the message contains the complete
  visual-test checklist and copy-ready commands (all True mods: `.\gradlew.bat :mods:modmenu:runClient`). A turn may
  end earlier only for a question to the owner – then say clearly what is still open.
- Failures: read the cause from `wait.sh`'s error lines (or the failing job's log), fix it, push once. No blind re-runs
  (except an obvious GitHub outage – say so).

**Fewer rounds, fewer credits**
- Check locally before pushing what can be checked locally: YAML of changed workflows
  (`python3 -c "import yaml,sys;yaml.safe_load(open(sys.argv[1]))" <file>`), shell syntax (`bash -n`), JSON files,
  Node tests (`backend/distribution`: `npm test`). Gradle cannot build in the workspace – read the code carefully and
  check unknown APIs with the api-dump workflow first, so one CI round is enough.
- Batch a package into one push; do not push half-finished steps that each need a run.
- Keep tool output small: filter logs with `grep`/`tail`, never dump whole CI logs or files into the chat.
- Parallelise independent work: start CI in the background, prepare docs and the next step meanwhile; independent
  lookups in one go.
- `main` moved before the merge: `git merge origin/main`, push, `tools/ci/wait.sh` again (in the background), then
  merge. The parallel matrix keeps this round short.

## Coordination between chats
- Each mod chat works on its own folder, spec and status file (`docs/status/README.md`); shared files get only
  additive edits (including the matrix in `build.yml`).
- **True Core lock:** set it in `docs/PROJECT_STATUS.md` (chat + date) right before the first Core commit, release it in
  the same push that brings the Core change into `main`. A lock older than 24 h without a matching open branch may be
  cleared by the main chat. Never wait for a lock – do other work meanwhile.
- A chat that needs another chat's change writes a request into its status file instead of waiting.

## Branch hygiene
- The Claude workspace cannot delete branches on GitHub (the proxy blocks it). Every chat creates many branches,
  so the owner runs `tools/git/cleanup-branches.ps1` now and then: it deletes only branches whose work is already in
  `main` and diagnostic branches older than one day, never branches younger than two hours, and asks first.
- Prefer reusing one branch per package (new commits on top) over a new `-r2`, `-r3` branch per attempt.
