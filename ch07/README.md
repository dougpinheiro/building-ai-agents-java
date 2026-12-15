# Chapter 7 code: RAG with pgvector
Baseline of Chapter 3 plus four Spring AI 2.1.0 modules (managed by the BOM): spring-ai-starter-vector-store-pgvector,
spring-ai-starter-model-transformers (all-MiniLM-L6-v2, runs in the JVM; downloaded on first use, ~90 MB),
spring-ai-rag and spring-ai-markdown-document-reader. The help-centre pages are in src/main/resources/docs.

Database (PostgreSQL with pgvector), user postgres / password postgres, database acme:

    docker run -d --name acme-db -p 5432:5432 -e POSTGRES_PASSWORD=postgres -e POSTGRES_DB=acme pgvector/pgvector:pg18-trixie

Run:

    mvn -q compile exec:java -Dexec.mainClass=acme.SimilarityDemo   # embeddings only, no database
    mvn -q compile exec:java -Dexec.mainClass=acme.IngestDemo       # loads the pages twice (database)
    mvn -q compile exec:java -Dexec.mainClass=acme.SearchDemo       # similarity search (database)
    mvn -q compile exec:java -Dexec.mainClass=acme.AnswerDemo       # RAG prompt, scripted chat model (database)
    mvn test                                                        # 5 tests: in-memory store, real embeddings
    mvn spring-boot:run                                             # loads the pages, asks llama3.2 (Ollama + database)

Note from testing: our sandbox could not reach publish.djl.ai, from where DJL downloads the PyTorch library
on first use; we put ai.djl.pytorch:pytorch-jni 2.7.1-0.36.0 and pytorch-native-cpu 2.7.1 (linux-x86_64)
from Maven Central on the class path instead. With normal network access nothing extra is needed.
