# Chapter 14 code: a crew of agents

Acme's support agent split into an order agent, a policy agent and a
writer, built in five ways:

- LangChain4j sequence (three model agents), LcCrews.sequence
- LangChain4j sequence with the order lookup in code, LcCrews.trimmed
- LangChain4j supervisor, LcCrews.supervisor
- Spring AI lead agent that calls the others through tools, SpringCrews.lead
- Spring AI sequence in plain Java, SpringCrews.sequence

Needs Ollama on http://localhost:11434 with llama3.2.

    mvn -q compile exec:java -Dexec.mainClass=acme.LcDemo -Dexec.args="supervisor"
    mvn -q compile exec:java -Dexec.mainClass=acme.SpringDemo
    mvn -q compile exec:java -Dexec.mainClass=acme.CompareDemo -Dexec.args="3"   # about 40 min on 4 CPU cores
    java -cp target/classes acme.Grade measurements/compare-raw.txt
    mvn test                                                                   # 5 tests, no Ollama

measurements/: compare-raw.txt (90 runs, one line per reply),
summary.txt (Grade of it), compare-task3-days.txt and its summary
(request 3 with "3 days ago" added to the order facts; the code was
set back afterwards), trace-*.txt and spring-demo.txt (single runs).
