package acme;

import java.util.ArrayList;
import java.util.List;
import org.springframework.ai.embedding.EmbeddingModel;

/** A cache that also answers questions that only look alike. */
class SemanticCache {

    record Entry(String question, float[] vector, String answer) {
    }

    record Match(Entry entry, double similarity) {
    }

    private final EmbeddingModel embeddings;
    private final double threshold;
    final List<Entry> entries = new ArrayList<>();

    SemanticCache(EmbeddingModel embeddings, double threshold) {
        this.embeddings = embeddings;
        this.threshold = threshold;
    }

    void put(String question, String answer) {
        entries.add(new Entry(question, embeddings.embed(question),
                answer));
    }

    /** The closest earlier question, if it is close enough. */
    Match find(String question) {
        float[] v = embeddings.embed(question);
        Match best = null;
        for (var e : entries) {
            double s = cosine(v, e.vector());
            if (best == null || s > best.similarity()) {
                best = new Match(e, s);
            }
        }
        return best != null && best.similarity() >= threshold
                ? best : null;
    }

    static double cosine(float[] a, float[] b) {
        double dot = 0, na = 0, nb = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        return dot / Math.sqrt(na * nb);
    }
}
