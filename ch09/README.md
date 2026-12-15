# Chapter 9 code: guardrails

The support agent of Chapter 6 (in-process tools) with three guards, all
Spring AI advisors: InputGuard (length limit, card numbers removed with the
Luhn check), TopicGuard (embeddings, all-MiniLM-L6-v2 in the JVM, threshold
0.35) and OutputGuard (no amounts of money, no orders of other customers).
Spring Boot 4.2.0, Spring AI 2.1.0 (BOM), Java 21. The embedding model is
downloaded on first use (~90 MB).

Run:

    mvn -q compile exec:java -Dexec.mainClass=acme.WordListDemo   # SafeGuardAdvisor
    mvn -q compile exec:java -Dexec.mainClass=acme.InputDemo      # input guard
    mvn -q compile exec:java -Dexec.mainClass=acme.TopicDemo      # topic scores
    mvn -q compile exec:java -Dexec.mainClass=acme.OutputDemo     # output guard
    mvn -q compile exec:java -Dexec.mainClass=acme.AgentDemo      # all guards, scripted model
    mvn test                                                      # 6 tests
    mvn spring-boot:run                                           # llama3.2 (Ollama)

Note from testing: as in Chapter 7, our sandbox could not reach publish.djl.ai;
we put ai.djl.pytorch:pytorch-jni 2.7.1-0.36.0 and pytorch-native-cpu 2.7.1
(linux-x86_64) from Maven Central on the class path. With normal network
access nothing extra is needed.
