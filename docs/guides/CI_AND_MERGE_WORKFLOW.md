# CI and merge workflow – rules for all chats (owner rule 2026-12-11)

Goal: every chat (main chat and mod chats) works independently and fast, never sits in a blocking wait for GitHub,
and still only green code reaches `main`.

## Why it was slow (analysis 2026-12-11)
1. **Blocking wait loops in the chats.** CI was awaited with `sleep 30` polling loops of up to 10 minutes (tool
   timeout). When the timeout hit, the loop moved to the background or was started again; the owner saw long silences.
2. **One long client test job.** `build.yml` started Minecraft ten times one after another (one game test per mod plus
   the Mod Menu run): 12–17 minutes per push, growing with every new mod.
3. **`main` moves often.** With up to ten chats pushing, `main` usually moved while a branch's CI ran. The branch then
   needed a merge of `main` and a complete new run before the fast-forward – the waiting started again.
4. **Full CI for documentation.** Pushes that changed only `docs/` or `*.md` ran the whole build and all game tests.
5. **Run lookup by branch.** "Newest run of the branch" (`gh run list --branch …`) can show a run of an older or a
   newer commit; a result could be attributed to the wrong commit.
6. **No local builds in the Claude workspace.** Its network does not allow Gradle/npm downloads, so compile errors were
   only found by CI – each typo cost a full CI round.
7. **Locks without expiry.** The True Core lock had no rule for a lock left behind by a finished or abandoned chat.

## What changed
| Change | Where |
|--------|-------|
| Client game tests run as **parallel matrix jobs**, one per mod (wall time = slowest mod, not the sum). New mods add one matrix line. | `.github/workflows/build.yml` |
| **Documentation-only pushes** (`docs/**`, `**/*.md`) start no build; they can be merged without a run. | `build.yml` (`paths-ignore`), `tools/ci/merge-to-main.sh` |
| **One-shot status per exact commit** with workflow links; exit code 0 green / 1 failed / 2 pending. Never waits. | `tools/ci/status.sh [commit]` |
| **Safe fast-forward** of `main`: only if `main` is an ancestor and the exact commit is green (or docs-only); otherwise it prints the next step and stops. | `tools/ci/merge-to-main.sh` |
| `concurrency: cancel-in-progress` per branch (already present) – an outdated run of the same branch is cancelled. | `build.yml` |
| Lock expiry rule (below). | `docs/status/README.md` |

## Binding rules
- **No long or blocking waits.** No `sleep` loops for CI, no repeated or restarted waiting loops, no keeping a chat open
  only to wait for an external build. A short single check (seconds) is fine.
- **Push, then check once.** After a push, check `tools/ci/status.sh <commit>` once, when there is a reason (e.g. after
  other work). If it is still running: tell the owner the current state, the CI status and the workflow link, and
  **end the turn**. The merge into `main` happens in a later turn.
- **Exact commit.** CI results always belong to the commit checked (`head_sha`), never to "the newest run of the branch".
- **Pending is not green.** A running or queued check is never reported as successful.
- **Merge rules stay.** Nothing reaches `main` with a failed or pending required check; use `tools/ci/merge-to-main.sh`.
  Docs-only changes are the only exception (they cannot change a build result).
- **Failures: cause first.** Read the failing job's log, find and fix the cause. Re-running without a cause is not allowed
  (except a clearly external hiccup such as a GitHub outage – say so).
- **Local checks first, where possible.** Node tests (`backend/distribution`: `npm test`) and other dependency-free
  checks run locally before the push. Gradle and the launcher cannot build in the Claude workspace (no package
  downloads); read the code carefully, check APIs (api-dump) and keep pushes focused, so one CI round is enough.
- **Batch your changes.** Finish a package, then push once – not many tiny pushes that each need a run.
- **`main` moved?** Merge `origin/main` into the branch, push, and continue with other work; check CI later.

## Coordination between chats
- Each mod chat works on its own folder, spec and status file (`docs/status/README.md`); shared files get only
  additive edits (this includes the matrix in `build.yml`).
- **True Core lock:** set it in `docs/PROJECT_STATUS.md` with chat + date right before the first Core commit, release it
  in the same push that brings the Core change into `main`. A lock older than 24 h without a matching open branch may be
  cleared by the main chat (note it in the commit message); every chat checks the lock date before waiting for it.
- A chat that needs another chat's change writes a request into its status file instead of waiting.
