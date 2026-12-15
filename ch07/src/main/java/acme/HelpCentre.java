package acme;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.*;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.*;
import org.springframework.stereotype.Component;

/** Acme's help-centre pages, cut into one piece per section. */
@Component
public class HelpCentre {

    private final ResourcePatternResolver files =
            new PathMatchingResourcePatternResolver();

    public List<Document> load() throws IOException {
        var pieces = new ArrayList<Document>();
        var pages = files.getResources("classpath:docs/*.md");
        for (Resource file : pages) {
            String source = file.getFilename();
            var config = MarkdownDocumentReaderConfig.builder()
                    .withAdditionalMetadata("source", source)
                    .build();
            var reader = new MarkdownDocumentReader(file, config);
            for (var d : reader.get()) {
                pieces.add(withStableId(d, source));
            }
        }
        return pieces;
    }

    /** Same file and section: same id, every time we load. */
    static Document withStableId(Document d, String source) {
        String key = source + "#" + d.getMetadata().get("title");
        var id = UUID.nameUUIDFromBytes(
                key.getBytes(StandardCharsets.UTF_8));
        return d.mutate().id(id.toString()).build();
    }
}
