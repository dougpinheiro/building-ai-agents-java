# Chapter 21 code: Acme's support agent, end to end

- SupportAgent: one turn through every layer (card check, prompt
  with the policy, session memory per customer and conversation,
  tools with identity from code, tool-call limit, ReplyCheck)
- SupportTools: getOrder (own orders only, no name or address),
  requestShippingRefund
- RefundPolicy, RefundDesk, RefundsEndpoint: the rule and amount
  in code, one request per order, a person decides
  (GET/POST /actuator/refunds)
- InputGuard (Chapter 9), ReplyCheck (Chapter 20, plus promises)
- AskController: POST /api/ask with X-Customer-Id (a stand-in
  for Spring Security's signed-in user)
- versions, rollout, metrics, health, Dockerfile, compose.yaml:
  Chapters 19 and 20
- E2eCase, E2eRun, resources/evals/e2e.json: 12 conversations
- prompts: acme-v1.st, acme-v2.st (stable)
- RefundReply: exercise solution
- measurements/: three end-to-end runs and an application session

    mvn test                    # 10 tests, no Ollama
    # with Ollama on localhost:11434 and llama3.2 pulled:
    scripts/measure.sh
    mvn package && java -jar target/acme-support-1.0.0.jar
    curl localhost:8080/api/ask -H 'X-Customer-Id: C-17' \
      -H 'Content-Type: application/json' \
      -d '{"conversationId":"a1","text":"Where is order 4822?"}'
    curl localhost:8080/actuator/refunds

Never expose /actuator/refunds or /actuator/rollout without
authentication; the X-Customer-Id header is for local runs only.
