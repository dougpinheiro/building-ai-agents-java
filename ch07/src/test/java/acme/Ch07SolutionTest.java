package acme;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.transformers.TransformersEmbeddingModel;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;

/** Exercise solution: write the help centre in customers' words. */
class Ch07SolutionTest {

    static final String QUESTION =
            "Can I post a phone battery to Funchal?";

    /** Names the towns customers write, next to the region. */
    static String withPlaceNames(String text) {
        return text.replace("Madeira",
                "Madeira (Funchal, Porto Santo)");
    }

    /** The best score for QUESTION against one section. */
    static double score(String section) throws Exception {
        var embeddings = new TransformersEmbeddingModel();
        embeddings.afterPropertiesSet();
        var store = SimpleVectorStore.builder(embeddings).build();
        store.add(List.of(new Document(section)));
        var hits = store.similaritySearch(SearchRequest.builder()
                .query(QUESTION).topK(1).build());
        return hits.get(0).getScore();
    }

    @Test
    void placeNamesLiftTheBatterySectionOverTheThreshold()
            throws Exception {
        Document battery = new HelpCentre().load().stream()
                .filter(d -> d.getText().contains("lithium"))
                .findFirst().orElseThrow();
        double before = score(battery.getText());
        double after = score(withPlaceNames(battery.getText()));
        System.out.printf("PASS before %.2f, after %.2f%n",
                before, after);
        assertTrue(before < 0.40);
        assertTrue(after >= 0.40);
    }
}
