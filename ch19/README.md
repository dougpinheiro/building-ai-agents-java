# Chapter 19 code: packaging and deploying the agent

- AskController: POST /api/ask; 400 for a bad question, 503 and a
  hand-off when the model server is down
- AgentProperties: validated settings (ACME_AGENT_MODEL, ...)
- OllamaHealth: readiness check (server up, model pulled)
- Warmup: exercise solution (acme.agent.warmup=true)
- SupportAgent, Orders, Policy: Chapter 16's agent, unchanged
- Dockerfile (layered JRE image, non-root), Dockerfile.naive
- compose.yaml: agent + ollama; compose.local.yaml reuses
  ~/.ollama for the book's measurements
- aws/task-definition.json: ECS on Fargate example (not run;
  ACCOUNT, REGION and roles are placeholders)
- scripts/: layers.sh, shutdown.sh, startup.sh, outage.sh, the
  measurements in measurements/

    mvn test                         # 7 tests, no Ollama, no Docker
    mvn package && docker build -t acme/support-agent:0.19.0 .
    docker compose up -d
    docker compose exec ollama ollama pull llama3.2
    curl -X POST localhost:8080/api/ask \
      -H 'Content-Type: application/json' \
      -d '{"text":"Where is my order 4822?"}'

layers.sh needs a local registry (docker run -d -p 5000:5000
registry:3). shutdown.sh and startup.sh use Ollama on the host
(--network host); startup.sh with COLD=1 drops the OS file cache
(needs root).
