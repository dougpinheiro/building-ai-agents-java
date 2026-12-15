# Chapter 13 code: human in the loop

The plan runner of Chapter 12 with approvals. ApprovalPolicy (code)
decides which steps need a person: every CHANGE_ADDRESS, and
REFUND_SHIPPING above 10 EUR (the amount comes from the order). The
runner saves a WAITING state with the question and stops; decide(...)
loads the state later, adds the decision (approve, approve with a
corrected detail, or reject) and continues. A rejection ends the run
without a new plan. Replies with numbers that no step produced are
replaced by a plain list of the outcomes.

Needs Ollama on http://localhost:11434 with llama3.2.

    mvn -q compile exec:java -Dexec.mainClass=acme.ApprovalDemo     # pause, approve, reject
    mvn -q compile exec:java -Dexec.mainClass=acme.ReplyCheckDemo   # after ApprovalDemo: 10 replies per run
    mvn test                                                        # 6 tests, no Ollama

The demos write run files to runs/. measurements/ holds the raw runs:
approval-1 (first version: new plan after a rejection), approval-2
(old writer prompt, invented ticket number), approval-3 (final code).
