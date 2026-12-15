# Chapter 12 code: planning, state and failure recovery

Planner asks the model for a Plan (at most 4 steps, order numbers as
four digits, enforced through the JSON schema) and checks it. PlanRunner
runs the steps, retries transient failures (Retry), saves a RunState
after every step (RunStore, one JSON file per run in runs/), uses
idempotency keys for tickets, and asks for one new plan after a
permanent failure. Spring Boot 4.2.0, Spring AI 2.1.0, Java 21.

Needs Ollama on http://localhost:11434 with llama3.2.

    mvn -q compile exec:java -Dexec.mainClass=acme.PlanDemo                   # five requests, temperature 0
    mvn -q compile exec:java -Dexec.mainClass=acme.PlanDemo -Dexec.args="0.8 10"
    mvn -q compile exec:java -Dexec.mainClass=acme.RunDemo                    # retries, state file
    mvn -q compile exec:java -Dexec.mainClass=acme.CrashDemo                  # crash and resume
    mvn -q compile exec:java -Dexec.mainClass=acme.ReplanDemo                 # permanent failure, new plan
    mvn test                                                                  # 6 tests, no Ollama

The demos write run files to runs/. measurements/ holds the raw runs
printed in the chapter, and endless-plan-notes.txt the first schema's
failure. Your results will differ.
