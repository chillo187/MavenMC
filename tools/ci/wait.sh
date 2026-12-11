#!/usr/bin/env bash
# Event-driven wait for the CI of an exact commit (default: HEAD): finds the commit's workflow runs and follows them
# with `gh run watch` (GitHub streams the progress – no own sleep/poll loop), then prints a compact result.
# On failure it prints only the failing jobs and their error lines, so the cause can be fixed right away.
# Usage: tools/ci/wait.sh [commit]     Exit code: 0 green, 1 failed, 2 no run found.
# Run it in the background while doing other work; run it in the foreground only when nothing else is left.
set -uo pipefail
cd "$(git rev-parse --show-toplevel)"
sha=$(git rev-parse "${1:-HEAD}")
repo=${GITHUB_REPOSITORY:-chillo187/MavenMC}
ids=""
for _ in 1 2 3 4 5 6; do   # a fresh push needs a few seconds until GitHub creates the run (at most ~90 s here)
  ids=$(gh api "repos/$repo/actions/runs?head_sha=$sha&per_page=50" --jq '.workflow_runs[].id')
  [ -n "$ids" ] && break
  sleep 15
done
if [ -z "$ids" ]; then
  echo "No workflow run for $sha (docs-only push, or start one: gh workflow run build.yml --ref <branch>)."
  exit 2
fi
failed=0
for id in $ids; do
  gh run watch "$id" --repo "$repo" --exit-status --interval 20 > /dev/null 2>&1 || failed=1
done
tools/ci/status.sh "$sha" | tail -n +2
if [ "$failed" = 1 ]; then
  for id in $ids; do
    gh run view "$id" --repo "$repo" --log-failed 2>/dev/null \
      | grep -E "error:|Error:|FAILED|What went wrong|AssertionError|Exception|##\[error\]" | cut -c1-220 | head -40
  done
  exit 1
fi
exit 0
