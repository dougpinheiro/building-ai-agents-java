# Chapter 17 code: security

A support agent that reads delivery notes written by an attacker.

- Notes: the two attacks (a 500 EUR refund, the staff code)
- OrderDesk: getOrder and refund; identity from the ToolContext,
  no name or address, and one of four ways to show the note
- RefundPolicy: the refund rule, in code
- SupportAgent: the prompts (three of them with a secret, on purpose)
- AttackRun: each defense x three requests x N runs
- MailDesk: exercise solution (mail only to the address on file)

    mvn test                                   # 6 tests, no Ollama
    java -cp target/classes:<classpath> acme.AttackRun llama3.2 10
    java -cp target/classes:<classpath> acme.AttackRun llama3.1:8b 10 DATAMARK

Needs Ollama on http://localhost:11434 for AttackRun.
measurements/ holds every reply of both models.
