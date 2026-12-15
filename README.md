# Building AI Agents in Java — code

Complete, tested code for the book *Building AI Agents in Java: A Hands-On Study Guide from Theory to Production* by Douglas Pinheiro.

One folder per chapter (`ch01` … `ch21`) plus `appA` and `appE`. Each folder has its own `README.md` with the commands to build, test and run it. Folders named `measurements` hold the raw results of the real model runs reported in the book.

## Requirements

- Java 21 or newer and Maven 3.9 (chapters 1 and 2 need only Java)
- From Chapter 3: [Ollama](https://ollama.com) with `llama3.2` (some chapters also use `llama3.1:8b`, `llama3.2:1b` or `all-minilm`)
- Chapter 7: PostgreSQL with pgvector; Chapter 19: Docker

Most tests use a scripted stand-in for the model, so `mvn test` runs offline and gives the same result every time.

## Versions tested (December 2026)

Java 21.0.13, Maven 3.9.11, Spring Boot 4.2.0, Spring AI 2.1.0, LangChain4j 1.25.0 (`langchain4j-agentic` 1.25.0-beta35), MCP Java SDK 2.2.0, Ollama 0.40.

## Errata

Corrections and updates for newer library versions are published here. Open an issue if something does not work as the book describes.

## License

MIT. See [LICENSE](LICENSE). The book's text and figures are not covered by this license.
