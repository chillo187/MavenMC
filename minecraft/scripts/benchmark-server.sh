#!/usr/bin/env bash
# Headless dedicated-server benchmark (docs/PERFORMANCE_STANDARDS.md).
#
# Usage (from the minecraft/ directory):
#   scripts/benchmark-server.sh <gradle-project> <run-label> <output-dir> [warmup-seconds]
#
# Starts `:<project>:runServer` with a fixed seed, force-loads an 8x8 chunk area around spawn,
# waits for warm-up, then records:
#   - startup time reported by the server ("Done (Xs)!")
#   - tick timing from three `/tick query` samples (average, P50, P95, P99)
#   - heap used after a full GC (jcmd GC.heap_info)
# Results are written as key=value lines to <output-dir>/<run-label>.properties.
# Accepting the Minecraft EULA for this automated test server was approved by the owner (2026-12-02).
set -euo pipefail

PROJECT="$1"
LABEL="$2"
OUT_DIR="$3"
WARMUP="${4:-45}"

RUN_DIR="$PROJECT/run"
LOG="$RUN_DIR/logs/latest.log"
mkdir -p "$RUN_DIR" "$OUT_DIR"
rm -rf "$RUN_DIR/world" "$RUN_DIR/logs"
echo "eula=true" > "$RUN_DIR/eula.txt"
cat > "$RUN_DIR/server.properties" <<EOF
level-seed=mavenmc-benchmark
view-distance=10
simulation-distance=10
pause-when-empty-seconds=-1
spawn-protection=0
EOF

FIFO="$(mktemp -u)"
mkfifo "$FIFO"
./gradlew ":$PROJECT:runServer" --console=plain < "$FIFO" > "$OUT_DIR/$LABEL-gradle.log" 2>&1 &
GRADLE_PID=$!
exec 3>"$FIFO"

send() { echo "$1" >&3; }

wait_for() {
  local pattern="$1" timeout="$2" waited=0
  until grep -qE "$pattern" "$LOG" 2>/dev/null; do
    sleep 1
    waited=$((waited + 1))
    if [ "$waited" -ge "$timeout" ]; then
      echo "Timed out waiting for: $pattern" >&2
      tail -50 "$OUT_DIR/$LABEL-gradle.log" >&2 || true
      kill "$GRADLE_PID" 2>/dev/null || true
      exit 1
    fi
  done
}

wait_for 'Done \([0-9.]+s\)!' 600
STARTUP="$(grep -oE 'Done \([0-9.]+s\)!' "$LOG" | head -1 | grep -oE '[0-9.]+')"

send "forceload add -64 -64 63 63"
sleep "$WARMUP"

for i in 1 2 3; do
  send "tick query"
  sleep 10
done

SERVER_PID="$(jcmd -l | grep -i 'devlaunchinjector\|KnotServer' | grep -vi gradle | awk '{print $1}' | head -1 || true)"
HEAP_USED_MB="unknown"
if [ -n "$SERVER_PID" ]; then
  jcmd "$SERVER_PID" GC.run > /dev/null
  sleep 2
  HEAP_KB="$(jcmd "$SERVER_PID" GC.heap_info | grep -oE 'used [0-9]+K' | head -1 | grep -oE '[0-9]+' || true)"
  [ -n "$HEAP_KB" ] && HEAP_USED_MB=$((HEAP_KB / 1024))
fi

send "stop"
exec 3>&-
wait "$GRADLE_PID" || true
rm -f "$FIFO"

cp "$LOG" "$OUT_DIR/$LABEL-server.log"
TICK_LINES="$(grep -E 'Average time per tick|Percentiles|P50' "$OUT_DIR/$LABEL-server.log" || true)"
{
  echo "label=$LABEL"
  echo "project=$PROJECT"
  echo "startup_seconds=$STARTUP"
  echo "heap_used_after_gc_mb=$HEAP_USED_MB"
  echo "mod_list=$(grep -oE '^[[:space:]]*- true_[a-z_]+ [^ ]+' "$OUT_DIR/$LABEL-server.log" | sed 's/^[[:space:]]*- //' | sort -u | tr '\n' ' ')"
  echo "tick_query_raw<<END"
  echo "$TICK_LINES"
  echo "END"
} > "$OUT_DIR/$LABEL.properties"
cat "$OUT_DIR/$LABEL.properties"
echo "--- relevant server log lines ($LABEL) ---"
grep -E 'Done \(|[Ff]orce|Marked|chunk|Average time per tick|Percentiles' "$OUT_DIR/$LABEL-server.log" | sed 's/^/  /' || true
