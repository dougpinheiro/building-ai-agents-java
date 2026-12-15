#!/usr/bin/env bash
# From docker run to the first answer, with and without warm-up.
# The model is unloaded first, as after a fresh deployment.
set -uo pipefail
ASK='{"text":"Where is my order 4822?"}'
now() { date +%s.%N; }
secs() { echo "$2 - $1" | bc; }

run() {  # $1 label, rest: docker -e options
  local label=$1; shift
  curl -s localhost:11434/api/generate \
       -d '{"model":"llama3.2","keep_alive":0}' >/dev/null
  # COLD=1: also empty the disk cache, as on a fresh machine
  if [ "${COLD:-0}" = 1 ]; then
    sync; echo 3 > /proc/sys/vm/drop_caches
  fi
  sleep 2
  local t0; t0=$(now)
  docker run -d --name starttest --network host "$@" \
         acme/support-agent:0.19.0 >/dev/null
  local up=""
  while true; do
    code=$(curl -s -o /dev/null -w '%{http_code}' \
           localhost:8080/actuator/health/readiness)
    if [ "$code" = 503 ] && [ -z "$up" ]; then up=$(now); fi
    [ "$code" = 200 ] && break
    sleep 0.2
  done
  local ready; ready=$(now)
  local ms; ms=$(curl -s -X POST localhost:8080/api/ask \
       -H 'Content-Type: application/json' -d "$ASK" \
       | python3 -c 'import json,sys; print(json.load(sys.stdin)["millis"])')
  local started; started=$(docker logs starttest 2>&1 \
       | grep -o 'Started SupportApp in [0-9.]* seconds')
  printf '%-14s %s | refusing from %4.1f s | ready %4.1f s | first answer %5d ms\n' \
    "$label" "$started" "$(secs $t0 ${up:-$t0})" \
    "$(secs $t0 $ready)" "$ms"
  docker rm -f starttest >/dev/null
}

for i in $(seq 1 "${RUNS:-3}"); do
  run "no warm-up"
  run "warm-up" -e ACME_AGENT_WARMUP=true
done
