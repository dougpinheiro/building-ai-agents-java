package acme;

import java.io.InputStream;
import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** The evaluation set: a JSON file kept next to the code. */
final class EvalSet {

    private EvalSet() {
    }

    static List<E2eCase> load(String resource) {
        try (InputStream in = EvalSet.class
                .getResourceAsStream(resource)) {
            return JsonMapper.builder().build().readValue(in,
                    new TypeReference<List<E2eCase>>() { });
        } catch (java.io.IOException e) {
            throw new IllegalStateException(resource, e);
        }
    }
}
