# Chapter 11 code: workflow patterns

Five workflows for Acme, each a small class that takes a ChatClient:
IncidentNotice (prompt chaining with a gate), SupportRouter (routing),
ReplyReview (parallel checks on virtual threads), WeeklyReport
(orchestrator and workers, with a plan check) and ReplyWriter
(evaluator and optimizer, with ListReviewer or ChecklistReviewer).
Spring Boot 4.2.0, Spring AI 2.1.0, Java 21.

Needs Ollama on http://localhost:11434 with the models:

    ollama pull llama3.2
    ollama pull llama3.1:8b        # only as the reviewer in 11.6

Run (each demo prints what the chapter shows):

    mvn -q compile exec:java -Dexec.mainClass=acme.ChainDemo
    mvn -q compile exec:java -Dexec.mainClass=acme.RouterDemo -Dexec.args="plain 0.0"
    #   prompt: plain | examples ; temperature
    mvn -q compile exec:java -Dexec.mainClass=acme.ReviewDemo
    #   restart Ollama with OLLAMA_NUM_PARALLEL=3 to compare
    mvn -q compile exec:java -Dexec.mainClass=acme.ReportDemo -Dexec.args="ids"
    #   first | ids
    mvn -q compile exec:java -Dexec.mainClass=acme.WriterDemo -Dexec.args="10 checklist llama3.1:8b"
    #   runs ; list | checklist ; reviewer model
    mvn test                       # 7 tests, scripted model, no Ollama

measurements/ holds the raw runs printed in the chapter. Your results
will differ.
