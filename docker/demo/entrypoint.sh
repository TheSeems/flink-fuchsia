#!/usr/bin/env bash
# JobManager + TaskManager in one container, plus the demo job. See docker/README.md.
set -euo pipefail

FLINK_HOME="${FLINK_HOME:-/opt/flink}"
LOG_DIR="$FLINK_HOME/log"
OPTIONAL_DIR="/opt/fuchsia/optional"
REST_URL="http://localhost:8081"
TOKEN=""

log() { printf '\n[fuchsia-demo] %s\n' "$*"; }

if [ "${FUCHSIA_AUTH:-open}" = "open" ]; then
  log "FUCHSIA_AUTH=open — installing the unrestricted authorizer: everyone is an admin."
  cp "$OPTIONAL_DIR/auth-unrestricted.jar" "$FLINK_HOME/lib/"
fi
if [ "${FUCHSIA_EXAMPLE_PLUGIN:-true}" = "true" ]; then
  cp "$OPTIONAL_DIR/plugin-example.jar" "$FLINK_HOME/lib/"
fi

# The base image bakes its build-time hostname into jobmanager.rpc.address, so it must be reset.
config_params=(
  "-Djobmanager.rpc.address=localhost"
  "-Dtaskmanager.host=localhost"
  "-Dtaskmanager.numberOfTaskSlots=${FUCHSIA_TASK_SLOTS:-4}"
  "-Dtaskmanager.memory.process.size=${FUCHSIA_TM_MEMORY:-2048m}"
  "-Djobmanager.memory.process.size=${FUCHSIA_JM_MEMORY:-1600m}"
  "-Drest.bind-address=0.0.0.0"
  "-Drest.address=0.0.0.0"
)
# `key: value` per line, as in the official Flink image.
if [ -n "${FLINK_PROPERTIES:-}" ]; then
  while IFS= read -r line; do
    [ -z "${line//[[:space:]]/}" ] && continue
    key="${line%%:*}"
    value="${line#*:}"
    config_params+=("-D$(printf '%s' "$key" | xargs)=$(printf '%s' "$value" | xargs)")
  done <<<"$FLINK_PROPERTIES"
fi
"$FLINK_HOME/bin/config-parser-utils.sh" \
  "$FLINK_HOME/conf" "$FLINK_HOME/bin" "$FLINK_HOME/lib" "${config_params[@]}"

"$FLINK_HOME/bin/jobmanager.sh" start
"$FLINK_HOME/bin/taskmanager.sh" start

tail -n +1 -F "$LOG_DIR"/*.log "$LOG_DIR"/*.out 2>/dev/null &
TAIL_PID=$!

shutdown() {
  log "shutting down..."
  "$FLINK_HOME/bin/taskmanager.sh" stop >/dev/null 2>&1 || true
  "$FLINK_HOME/bin/jobmanager.sh" stop >/dev/null 2>&1 || true
  kill "$TAIL_PID" 2>/dev/null || true
  exit 0
}
trap shutdown TERM INT

wait_for_rest() {
  for _ in $(seq 1 60); do
    curl -fsS "$REST_URL/config" >/dev/null 2>&1 && return 0
    sleep 2
  done
  return 1
}

read_token() {
  local jm_log
  for _ in $(seq 1 30); do
    jm_log=$(ls -t "$LOG_DIR"/*standalonesession*.log 2>/dev/null | head -1 || true)
    if [ -n "$jm_log" ]; then
      TOKEN=$(sed -n 's/.*Security token: *//p' "$jm_log" | head -1 | tr -d '\r')
      [ -n "$TOKEN" ] && return 0
    fi
    sleep 1
  done
  return 1
}

submit_demo_job() {
  local auth=() resp jar_id
  [ -n "$TOKEN" ] && auth=(-H "X-Fuchsia-Token: $TOKEN")
  resp=$(curl -fsS "${auth[@]}" -F "jarfile=@/opt/fuchsia/demo-job.jar" "$REST_URL/jars/upload") || return 1
  jar_id=$(printf '%s' "$resp" | sed -n 's/.*"filename"[[:space:]]*:[[:space:]]*"\([^"]*\)".*/\1/p')
  jar_id="${jar_id##*/}"
  [ -n "$jar_id" ] || return 1
  curl -fsS "${auth[@]}" -X POST "$REST_URL/jars/$jar_id/run?parallelism=${FUCHSIA_DEMO_PARALLELISM:-2}" >/dev/null
}

if ! wait_for_rest; then
  log "the JobManager REST endpoint never came up — see the log above."
  wait "$TAIL_PID"
  exit 1
fi

if [ "${FUCHSIA_AUTH:-open}" = "token" ]; then
  read_token || log "could not read the security token from the JobManager log."
fi

if [ "${FUCHSIA_DEMO_JOB:-true}" = "true" ]; then
  if submit_demo_job; then
    log "submitted the demo job (~33 vertices, one CPU-hot operator)."
  else
    log "demo job submission failed — the dashboard still works; submit a jar from the UI."
  fi
fi

line="========================================================================"
if [ -n "$TOKEN" ]; then
  printf '\n%s\n  Fuchsia demo is up:  %s\n\n  Anonymous access is READ-ONLY. To unlock admin actions, open the\n  account menu (top right) and paste this security token:\n\n      %s\n\n%s\n\n' \
    "$line" "http://localhost:8081" "$TOKEN" "$line"
else
  printf '\n%s\n  Fuchsia demo is up:  %s\n\n  Authorization is wide open (FUCHSIA_AUTH=open) — every visitor is an\n  admin. Run with -e FUCHSIA_AUTH=token to see the RBAC gate in action.\n%s\n\n' \
    "$line" "http://localhost:8081" "$line"
fi

wait "$TAIL_PID"
