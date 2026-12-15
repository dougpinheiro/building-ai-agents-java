package acme;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/** Same question, same answer, for general questions only. */
class ExactCache {

    record Entry(String answer, Instant expires) {
    }

    private final Map<String, Entry> entries =
            new ConcurrentHashMap<>();
    private final Duration ttl;
    private final Clock clock;
    int hits;
    int misses;

    ExactCache(Duration ttl, Clock clock) {
        this.ttl = ttl;
        this.clock = clock;
    }

    /** Lower case, single spaces, no final punctuation. */
    static String key(String question) {
        return question.toLowerCase(Locale.ROOT).strip()
                .replaceAll("\\s+", " ")
                .replaceAll("[?.!]+$", "");
    }

    /** Only general questions: a digit may be an order number. */
    static boolean cacheable(String question) {
        return !question.matches(".*\\d.*");
    }

    String answer(String question, Function<String, String> model) {
        if (!cacheable(question)) {
            misses++;
            return model.apply(question);
        }
        String key = key(question);
        var entry = entries.get(key);
        if (entry != null
                && clock.instant().isBefore(entry.expires())) {
            hits++;
            return entry.answer();
        }
        misses++;
        String answer = model.apply(question);
        entries.put(key,
                new Entry(answer, clock.instant().plus(ttl)));
        return answer;
    }
}
