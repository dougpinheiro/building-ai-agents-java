package acme;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.*;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/** Lets through only questions about what Acme's support does. */
@Component
public class TopicGuard implements CallAdvisor {

    private static final Logger log =
            LoggerFactory.getLogger(TopicGuard.class);

    static final List<String> EXAMPLES = List.of(
            "Where is my parcel?",
            "My order is late.",
            "The box arrived damaged.",
            "How do I return an item?",
            "I want a refund.",
            "Can I change the delivery address?",
            "How much does delivery cost?",
            "I want to talk to a person.");

    static final double THRESHOLD = 0.35;

    static final String OFF_TOPIC = "I can only help with "
            + "Acme orders, deliveries and returns.";

    private final EmbeddingModel embeddings;
    private final List<float[]> examples;

    public TopicGuard(EmbeddingModel embeddings) {
        this.embeddings = embeddings;
        this.examples = embeddings.embed(EXAMPLES);
    }

    /** Closeness to the nearest example, from -1 to 1. */
    double score(String text) {
        float[] v = embeddings.embed(text);
        return examples.stream()
                .mapToDouble(e -> cosine(v, e))
                .max().orElse(0);
    }

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request,
                                         CallAdvisorChain chain) {
        String text = request.prompt().getUserMessage().getText();
        double score = score(text);
        if (score < THRESHOLD) {
            log.info("Off topic ({})", String.format("%.2f", score));
            return Refusal.of(request, OFF_TOPIC);
        }
        return chain.nextCall(request);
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

    @Override
    public String getName() {
        return "TopicGuard";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 110;
    }
}
