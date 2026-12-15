package acme;

import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;

/** Finds the closest sections for a few questions. */
@EnableAutoConfiguration
public class SearchDemo {

    public static void main(String[] args) {
        var context = SpringApplication.run(SearchDemo.class,
                "--logging.level.root=WARN");
        var store = context.getBean(VectorStore.class);
        String[] questions = {
            "My parcel is a week late, what now?",
            "The vase came broken",
            "Can I post a phone battery to Funchal?",
            "Will I get my money back if I return it?",
            "What's the weather in Lisbon tomorrow?",
        };
        for (String q : questions) {
            System.out.println(q);
            var request = SearchRequest.builder()
                    .query(q).topK(2).build();
            for (var d : store.similaritySearch(request)) {
                System.out.printf("  %.2f %s | %s%n", d.getScore(),
                        d.getMetadata().get("source"),
                        d.getMetadata().get("title"));
            }
        }
        context.close();
    }
}
