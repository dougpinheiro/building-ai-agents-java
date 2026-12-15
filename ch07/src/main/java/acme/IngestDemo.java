package acme;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Loads the help centre into PostgreSQL, twice, two ways. */
@EnableAutoConfiguration
@Import(HelpCentre.class)
public class IngestDemo {

    public static void main(String[] args) throws Exception {
        var context = SpringApplication.run(IngestDemo.class,
                "--logging.level.root=WARN");
        var centre = context.getBean(HelpCentre.class);
        var store = context.getBean(VectorStore.class);
        var db = context.getBean(JdbcTemplate.class);
        String count = "SELECT count(*) FROM vector_store";
        db.update("DELETE FROM vector_store");

        var pieces = centre.load();
        System.out.println("Pieces: " + pieces.size());
        for (var p : pieces.subList(0, 3)) {
            var m = p.getMetadata();
            System.out.println("  " + m.get("source") + " | "
                    + m.get("title") + " | "
                    + p.getText().length() + " chars");
        }

        // Naive: a new random id for every piece, every time.
        for (int run = 1; run <= 2; run++) {
            store.add(pieces.stream()
                    .map(p -> new Document(p.getText(),
                            p.getMetadata()))
                    .toList());
        }
        System.out.println("Random ids, loaded twice: "
                + db.queryForObject(count, Integer.class) + " rows");

        db.update("DELETE FROM vector_store");
        store.add(centre.load());
        store.add(centre.load());
        System.out.println("Stable ids, loaded twice: "
                + db.queryForObject(count, Integer.class) + " rows");
        context.close();
    }
}
