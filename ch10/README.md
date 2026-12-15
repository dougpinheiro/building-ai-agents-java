# Chapter 10 code: the ReAct loop with a real model

ReactAgent runs the tool loop itself: one ChatClient call per model turn
(AdvisorParams.toolCallingAdvisorAutoRegister(false)), tools run with
ToolCallingManager, a step limit, a repeated-call check and (optionally) a
nudge for tool calls written as text. Spring Boot 4.2.0, Spring AI 2.1.0, Java 21.

Needs Ollama on http://localhost:11434 with the models:

    ollama pull llama3.2
    ollama pull llama3.1:8b        # only for the comparison in 10.5

Run:

    mvn -q compile exec:java -Dexec.mainClass=acme.ReactDemo                        # three questions, with trace
    mvn -q compile exec:java -Dexec.mainClass=acme.ReliabilityDemo -Dexec.args="first llama3.2"
    #   versions: first | prompt | tools | loop ; model: llama3.2 | llama3.1:8b
    #   writes every run to runs-<version>-<model>.txt
    mvn test                                                                        # 4 tests, scripted model, no Ollama

measurements/ holds the runs printed in the chapter (sum*.txt: summaries,
runs*.txt: every run with its steps and answer). Your counts will differ.
