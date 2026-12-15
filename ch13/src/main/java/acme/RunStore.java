package acme;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;
import tools.jackson.databind.json.JsonMapper;

/** One JSON file per run, replaced in one step on every save. */
public class RunStore {

    private final Path dir;
    private final JsonMapper json = JsonMapper.builder().build();

    public RunStore(Path dir) {
        this.dir = dir;
    }

    public void save(RunState state) {
        try {
            Files.createDirectories(dir);
            Path tmp = dir.resolve(state.runId() + ".json.tmp");
            Files.writeString(tmp, json
                    .writerWithDefaultPrettyPrinter()
                    .writeValueAsString(state));
            // A reader sees the old file or the new one, never half
            Files.move(tmp, dir.resolve(state.runId() + ".json"),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Optional<RunState> load(String runId) {
        Path file = dir.resolve(runId + ".json");
        if (!Files.exists(file)) {
            return Optional.empty();
        }
        try {
            return Optional.of(json.readValue(
                    Files.readString(file), RunState.class));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
