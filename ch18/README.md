# Chapter 18 code: cost and latency

- Handbook: a 600-token system prompt
- Timing: load / prompt / output times from Ollama's metadata
- LatencyProbe: cold start, fixed prefix, changing first line,
  long answers
- FaqRun + Faq: handbook questions with a word check per answer
- ExactCache, SemanticCache, CacheProbe: caching, and how close
  paraphrases and traps are
- StreamProbe: time to the first words
- ModelRouter + Spending: cheapest good route; DailyBudget is the
  exercise solution

    mvn test                                   # 6 tests, no Ollama
    java -cp target/classes:<classpath> acme.LatencyProbe llama3.2
    java -cp target/classes:<classpath> acme.FaqRun llama3.1:8b 3
    java -cp target/classes:<classpath> acme.CacheProbe
    java -cp target/classes:<classpath> acme.StreamProbe

Needs Ollama on http://localhost:11434 with llama3.2, llama3.1:8b
and all-minilm (ollama pull all-minilm) for the probes.
LatencyProbe unloads the model first (keep_alive 0).
