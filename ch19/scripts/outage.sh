#!/usr/bin/env bash
# What do the probes and a customer see while Ollama is down?
# RETRY=default puts back Spring AI's retry settings.
set -uo pipefail
cd "$(dirname "$0")/.."
extra=/tmp/compose.retry.yaml
if [ "${RETRY:-ours}" = default ]; then
  printf 'services:\n  agent:\n    environment:\n%s\n%s\n' \
    '      SPRING_AI_RETRY_MAX_ATTEMPTS: "10"' \
    '      SPRING_AI_RETRY_BACKOFF_INITIAL_INTERVAL: 2s' > $extra
else
  printf 'services: {}\n' > $extra
fi
DC="docker compose -f compose.yaml -f compose.local.yaml -f $extra"
ASK='{"text":"Where is my order 4822?"}'
$DC up -d --wait >/dev/null 2>&1
curl -s -X POST localhost:8080/api/ask \
     -H 'Content-Type: application/json' -d "$ASK" >/dev/null
t0=$(date +%s)
echo "  t  readiness liveness docker-health"
while true; do
  t=$(( $(date +%s) - t0 ))
  if [ "$t" -ge 10 ] && [ -z "${stopped:-}" ]; then
    $DC stop ollama >/dev/null 2>&1; stopped=1
    echo "-- $t s: ollama stopped"
  fi
  if [ "$t" -ge 20 ] && [ -z "${body:-}" ]; then
    body=$(curl -s localhost:8080/actuator/health/readiness)
  fi
  if [ "$t" -ge 15 ] && [ -z "${asked:-}" ]; then
    asked=1
    ( s=$(date +%s.%N)
      r=$(curl -s -X POST localhost:8080/api/ask \
          -H 'Content-Type: application/json' -d "$ASK" \
          -w ' [%{http_code}]')
      e=$(echo "$(date +%s.%N) - $s" | bc)
      echo "-- customer asked at 15 s, answered after $e s: ${r:0:150}"
    ) &
  fi
  if [ "$t" -ge 40 ] && [ -z "${started:-}" ]; then
    $DC start ollama >/dev/null 2>&1; started=1
    echo "-- $t s: ollama started"
  fi
  [ "$t" -ge 100 ] && break
  r=$(curl -s -o /dev/null -w '%{http_code}' \
      localhost:8080/actuator/health/readiness)
  l=$(curl -s -o /dev/null -w '%{http_code}' \
      localhost:8080/actuator/health/liveness)
  h=$(docker inspect -f '{{.State.Health.Status}}' \
      "$($DC ps -q agent)")
  printf '%3d  %s       %s      %s\n' "$t" "$r" "$l" "$h"
  sleep 2
done
wait
echo "-- readiness body at 20 s: $body"
$DC down >/dev/null 2>&1
