#!/usr/bin/env bash
# The chapter's real runs, one after another (Ollama has one slot)
set -uo pipefail
cd "$(dirname "$0")/.."
mvn -q compile dependency:build-classpath \
    -Dmdep.outputFile=target/cp.txt
CP=target/classes:$(cat target/cp.txt)
run() { java -cp "$CP" "$@" 2>&1 | grep -v Picked; }
run acme.EvalGate 5 support-v1:llama3.2 support-v2:llama3.2 \
    > measurements/gate-llama3.2.txt
run acme.EvalGate 5 support-v1:llama3.1:8b \
    > measurements/gate-llama3.1-8b.txt   # about 3 min a reply on CPU
run acme.EvalGate 5 support-v1:llama3.2:1b \
    > measurements/gate-llama3.2-1b.txt
# Canary A: a smaller model; canary B: the friendlier prompt
run acme.CanaryRun 120 support-v1:llama3.2 support-v1:llama3.2:1b 25 \
    > measurements/canary-1b.txt
run acme.CanaryRun 120 support-v1:llama3.2 support-v2:llama3.2 25 \
    > measurements/canary-v2.txt
