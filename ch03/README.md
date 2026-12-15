# Chapter 3 code: the first real call with Spring AI
Requires Java 21+, Maven 3.6.3+ (tested 3.9.11). Spring Boot 4.2.0, Spring AI 2.1.0.
For the real call: Ollama running on localhost:11434 and `ollama pull llama3.2`.

    java src/main/java/acme/EnvCheck.java     # checks Java, Ollama, key
    mvn test                                  # fake model, no Ollama needed
    mvn spring-boot:run                       # real call to the local model
    java solution/acme/Ch03Solution.java      # exercise solution
