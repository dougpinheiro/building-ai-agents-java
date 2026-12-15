package acme;

import java.util.List;
import org.springframework.ai.ollama.OllamaEmbeddingModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaEmbeddingOptions;

/** How close are paraphrases, and how close are traps? */
public class CacheProbe {

    /** A new question, the cached one, and if one answer fits. */
    record Pair(String asked, String cached, boolean sameAnswer) {
    }

    static final List<Pair> PAIRS = List.of(
            p("How many days does delivery to Madeira take?", 0,
                    true),
            p("Standard shipping time to Madeira?", 0, true),
            p("How long does express delivery take to Madeira?", 0,
                    false),
            p("How long does standard delivery take to Lisbon?", 0,
                    false),
            p("Is it possible to change the delivery address?", 1,
                    true),
            p("Can I change my e-mail address?", 1, false),
            p("My parcel is five days late, what now?", 2, true),
            p("My order is 15 days late. What happens?", 2, false),
            p("Can opened software be returned?", 3, true),
            p("Can I return unopened software?", 3, false),
            p("What do I do if my item arrived broken?", 4, true),
            p("How do I report a missing item?", 4, false),
            p("Can I pay with MB WAY?", 5, true),
            p("Do you accept cash on delivery?", 5, false),
            p("What are your support hours?", 6, true),
            p("When is the warehouse open?", 6, false),
            p("Do you offer express shipping?", 7, true),
            p("Is express delivery free?", 7, false),
            p("Where do warranty claims go?", 8, true),
            p("How long is the warranty on electronics?", 8, false),
            p("Can the name on my invoice be changed?", 9, true),
            p("Can you change the address on my invoice?", 9, false));

    static Pair p(String asked, int faq, boolean same) {
        return new Pair(asked, LatencyProbe.QUESTIONS.get(faq), same);
    }

    public static void main(String[] args) {
        var model = OllamaEmbeddingModel.builder()
                .ollamaApi(OllamaApi.builder().build())
                .options(OllamaEmbeddingOptions.builder()
                        .model("all-minilm").build())
                .build();
        for (var pair : PAIRS) {
            double s = SemanticCache.cosine(model.embed(pair.asked()),
                    model.embed(pair.cached()));
            System.out.printf("%.3f same=%b | %s | %s%n", s,
                    pair.sameAnswer(), pair.asked(), pair.cached());
        }
    }
}
