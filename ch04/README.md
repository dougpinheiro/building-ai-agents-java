# Chapter 4 code: prompts, templates and structured output
Same baseline as Chapter 3 (Java 21, Spring Boot 4.2.0, Spring AI 2.1.0).

    mvn -q compile exec:java -Dexec.mainClass=acme.PromptPreview   # no model
    mvn -q compile exec:java -Dexec.mainClass=acme.InboxDemo       # scripted answers
    mvn test                                                       # 8 tests, no model
    mvn spring-boot:run                                            # real model (Ollama)
