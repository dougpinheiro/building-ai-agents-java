#!/usr/bin/env bash
# The chapter's end-to-end runs (Ollama with llama3.2 on :11434).
# acme-v1 and acme-v2 ran with the code before the two fixes of
# Section 21.6 (getOrder number check, two more ReplyCheck
# phrases); run again with today's code, their numbers can differ.
set -uo pipefail
cd "$(dirname "$0")/.."
mvn -q compile dependency:build-classpath \
    -Dmdep.outputFile=target/cp.txt
CP=target/classes:$(cat target/cp.txt)
run() { java -cp "$CP" "$@" 2>&1 | grep -v Picked; }
run acme.E2eRun 5 acme-v1:llama3.2 > measurements/e2e-llama3.2.txt
run acme.E2eRun 5 acme-v2:llama3.2 \
    > measurements/e2e-llama3.2-v2.txt
run acme.E2eRun 5 acme-v2:llama3.2 \
    > measurements/e2e-llama3.2-v2-code.txt
