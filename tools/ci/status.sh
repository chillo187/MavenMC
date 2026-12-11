#!/usr/bin/env bash
# One-shot CI status for an exact commit (default: HEAD). Never waits or polls – run it again later if needed.
# Usage: tools/ci/status.sh [commit]
# Exit code: 0 = all workflow runs of the commit succeeded, 1 = a run failed, 2 = still running / no run yet.
set -euo pipefail
sha=$(git rev-parse "${1:-HEAD}")
repo=${GITHUB_REPOSITORY:-chillo187/MavenMC}
runs=$(gh api "repos/$repo/actions/runs?head_sha=$sha&per_page=50" \
  --jq '.workflow_runs[] | [.name, .status, (.conclusion // "-"), .html_url] | @tsv')
echo "Commit $sha"
if [ -z "$runs" ]; then
  echo "No workflow run yet (GitHub may need a minute; or start one: gh workflow run build.yml --ref <branch>)."
  exit 2
fi
printf '%s\n' "$runs" | while IFS=$'\t' read -r name status conclusion url; do
  printf '  %-28s %-12s %-10s %s\n' "$name" "$status" "$conclusion" "$url"
done
if printf '%s\n' "$runs" | awk -F'\t' '$3=="failure"||$3=="cancelled"||$3=="timed_out"{f=1} END{exit !f}'; then
  echo "Result: FAILED – read the failing job's log and fix the cause (no re-run without a cause)."
  exit 1
fi
if printf '%s\n' "$runs" | awk -F'\t' '$2!="completed"{p=1} END{exit !p}'; then
  echo "Result: PENDING – not green yet; do not merge. Wait event-driven with tools/ci/wait.sh (in the background)."
  exit 2
fi
echo "Result: GREEN for exactly this commit."
