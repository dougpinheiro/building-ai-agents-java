# Chapter 5 code: memory (Spring AI session API) and streaming
Same baseline as Chapter 3, plus spring-ai-session-advisor (managed by the Spring AI 2.1.0 BOM).

    mvn -q compile exec:java -Dexec.mainClass=acme.MemoryDemo   # scripted answers
    mvn -q compile exec:java -Dexec.mainClass=acme.StreamDemo   # scripted, timed
    mvn test                                                    # 6 tests, no model
    mvn spring-boot:run                                         # real model (Ollama)
