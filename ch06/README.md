# Chapter 6 code: tools (tool calling)
Same baseline as Chapter 3 (Spring Boot 4.2.0, Spring AI 2.1.0, Ollama starter). No extra modules.

    mvn -q compile exec:java -Dexec.mainClass=acme.SchemaDemo    # what the model is told
    mvn -q compile exec:java -Dexec.mainClass=acme.ToolLoopDemo  # one question, round by round (scripted)
    mvn -q compile exec:java -Dexec.mainClass=acme.GuardDemo     # Ana asks about Bruno's order (scripted)
    mvn -q compile exec:java -Dexec.mainClass=acme.LimitDemo     # a model that never stops (scripted, Spring context)
    mvn test                                                     # 8 tests, no model
    mvn spring-boot:run                                          # real model (Ollama, llama3.2)

The tool limits in application.properties (3 per tool, 6 in total) are used by LimitDemo and by the real app.
