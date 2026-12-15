package acme;

import org.springframework.ai.chat.model.ChatResponse;

/** Where the time of one Ollama call went, from its metadata. */
record Timing(long loadMs, long promptTokens, long promptMs,
        long outputTokens, long outputMs, long totalMs) {

    static Timing of(ChatResponse response) {
        var m = response.getMetadata();
        return new Timing(ms(m.get("load-duration")),
                number(m.get("prompt-eval-count")),
                ms(m.get("prompt-eval-duration")),
                number(m.get("eval-count")),
                ms(m.get("eval-duration")),
                ms(m.get("total-duration")));
    }

    // Ollama reports durations; Spring AI passes them on
    private static long ms(Object value) {
        if (value instanceof java.time.Duration d) {
            return d.toMillis();
        }
        return value == null ? 0 : number(value) / 1_000_000;
    }

    private static long number(Object value) {
        return value == null ? 0 : ((Number) value).longValue();
    }

    @Override
    public String toString() {
        return String.format("load=%d ms prompt=%d tok/%d ms"
                        + " output=%d tok/%d ms total=%d ms",
                loadMs, promptTokens, promptMs, outputTokens,
                outputMs, totalMs);
    }
}
