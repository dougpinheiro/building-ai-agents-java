# Chapter 16 code: observability

The lead agent of Chapter 14 (getOrder + policy agent as a tool),
observed with Micrometer and OpenTelemetry.

- TraceRecorder: SpanExporter bean that keeps spans in memory and
  prints them as a tree
- TraceDemo: one request and its trace (optional first argument:
  the request text)
- MetricsDemo: six requests twice, one line per request, then the
  Spring AI meters and our cost counter
- CostMeter + Prices: tokens times example prices (not real ones)
- RedactingFilter: masks the customer in tool results in spans
- CallsPerRequest: exercise solution (model calls per request)

    mvn test                                   # 6 tests, no Ollama
    java -cp target/classes:<classpath> acme.TraceDemo
    java -cp target/classes:<classpath> acme.TraceDemo "Where is order 4822?" \
        --spring.ai.tools.observations.include-content=true
    java -cp target/classes:<classpath> acme.MetricsDemo

Needs Ollama on http://localhost:11434 with llama3.2 for the demos.
measurements/ holds every version's traces and metrics, including
the runs with the two bugs that the traces found (see audit report).
