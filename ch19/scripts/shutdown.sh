#!/usr/bin/env bash
# What happens to a slow request when the container is stopped?
# The question asks for a long answer: 20-35 s with llama3.2.
set -uo pipefail
ASK='{"text":"Write a detailed, numbered guide to every rule in the Acme support policy, with one example for each rule."}'
SHORT='{"text":"Where is my order 4822?"}'

run() {  # $1 label, $2 image, $3 stop timeout, rest: docker -e
  local label=$1 image=$2 wait=$3; shift 3
  docker run -d --name stoptest --network host "$@" \
         "$image" >/dev/null
  until curl -sf localhost:8080/actuator/health/readiness \
        >/dev/null; do sleep 1; done
  # warm the model so every run starts from the same place
  curl -s -X POST localhost:8080/api/ask \
       -H 'Content-Type: application/json' -d "$SHORT" >/dev/null
  local t0; t0=$(date +%s.%N)
  curl -s -o /tmp/reply.json -w '%{http_code}' \
       -X POST localhost:8080/api/ask \
       -H 'Content-Type: application/json' -d "$ASK" \
       > /tmp/code.txt 2>/dev/null &
  local ask=$!
  sleep 2
  local s0; s0=$(date +%s.%N)
  docker stop ${wait:+-t $wait} stoptest >/dev/null &
  local stop=$!
  sleep 3   # a new customer arrives while we are stopping
  local late; late=$(curl -s -o /dev/null -w '%{http_code}' \
       -X POST localhost:8080/api/ask \
       -H 'Content-Type: application/json' -d "$SHORT")
  wait $stop
  local s1; s1=$(date +%s.%N)
  wait $ask
  local t1; t1=$(date +%s.%N)
  local exit; exit=$(docker inspect -f '{{.State.ExitCode}}' \
       stoptest)
  printf '%-34s stop %5.1f s  exit %3s  in-flight %s after %4.1f s  new %s\n' \
    "$label" "$(echo "$s1 - $s0" | bc)" "$exit" \
    "$(cat /tmp/code.txt)" "$(echo "$t1 - $t0" | bc)" "$late"
  docker rm stoptest >/dev/null
}

run "A shell form, docker stop"  acme/support-agent:naive  ""
run "B exec form, docker stop"   acme/support-agent:0.19.0 ""
run "C exec form, stop -t 60"    acme/support-agent:0.19.0 60
# An answer that outlives Spring's phase, without waiting minutes
run "D C + shutdown phase 5s"    acme/support-agent:0.19.0 60 \
    -e SPRING_LIFECYCLE_TIMEOUT_PER_SHUTDOWN_PHASE=5s
run "E C + server.shutdown=immediate" acme/support-agent:0.19.0 60 \
    -e SERVER_SHUTDOWN=immediate
