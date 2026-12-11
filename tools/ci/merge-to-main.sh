#!/usr/bin/env bash
# Fast-forwards main to the current branch – only if that is safe. Never waits; exits with a clear message.
#   - main must be an ancestor of HEAD (otherwise: merge origin/main, push, let CI run, try again later),
#   - HEAD must be green in CI (tools/ci/status.sh), unless the change against main touches only
#     documentation (docs/**, *.md), which no build or test reads.
# Usage: tools/ci/merge-to-main.sh
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"
git fetch -q origin main
branch=$(git rev-parse --abbrev-ref HEAD)
if ! git merge-base --is-ancestor origin/main HEAD; then
  echo "main has moved. Next steps (no waiting):"
  echo "  git merge origin/main && git push origin $branch   # then check CI later with tools/ci/status.sh"
  exit 3
fi
if [ "$(git rev-parse origin/main)" = "$(git rev-parse HEAD)" ]; then
  echo "Nothing to merge: main already is at HEAD."
  exit 0
fi
if git diff --name-only origin/main HEAD | grep -vqE '^docs/|\.md$'; then
  if ! tools/ci/status.sh HEAD; then
    echo "Not merged: CI is not green for this exact commit."
    exit 2
  fi
else
  echo "Documentation-only change against main: no CI run needed."
fi
git push -q origin HEAD:refs/heads/main
echo "main fast-forwarded to $(git rev-parse --short HEAD)."
