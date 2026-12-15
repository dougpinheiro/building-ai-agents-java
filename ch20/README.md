# Chapter 20 code: operating and governing the agent

- PromptCatalog, AgentVersion, ModelDigests: versions you can
  name (prompt hash, model digest, options); label such as
  support-v1@8d56f129+llama3.2@a80c4f17/t0.2
- Rollout, RolloutProperties, RolloutConfig: canary by a hash of
  the customer id; percent 0 is the off switch
- RolloutEndpoint: GET/POST /actuator/rollout
- VersionMetrics, ReplyCheck: replies and latency by version;
  checks that need no answer key (invented offers, tool call as
  text)
- AskController: X-Agent-Version header, outcome per reply
- EvalCase, EvalSet, Wilson, EvalGate: the evaluation gate
  (resources/evals/support.json, 9 cases)
- CanaryJudge, CanaryRun: live comparison and automatic rollback
- LatencyGuard: exercise solution
- prompts: resources/prompts/support-v1.st, support-v2.st
- measurements/: real runs (gate, canaries, endpoint);
  scripts/measure.sh

    mvn test                         # 14 tests, no Ollama
    # with Ollama on localhost:11434 and llama3.2 pulled:
    scripts/measure.sh
    curl localhost:8080/actuator/rollout
    curl -X POST localhost:8080/actuator/rollout \
      -H 'Content-Type: application/json' -d '{"percent":0}'

The rollout state lives in memory: with several instances, keep
the percentage in a shared store or a feature-flag service.
