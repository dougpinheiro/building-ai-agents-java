package acme;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class Ch12SolutionTest {

    /** Runs that a crash left unfinished, oldest id first. */
    static List<RunState> unfinished(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        var store = new RunStore(dir);
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(f -> f.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .sorted()
                    .map(id -> store.load(id).orElseThrow())
                    .filter(s -> s.status()
                            == RunState.Status.RUNNING)
                    .toList();
        }
    }

    @Test
    void findsOnlyRunsThatAreStillRunning(@TempDir Path dir)
            throws IOException {
        var store = new RunStore(dir);
        var plan = PlanRunnerTest.PLAN;
        store.save(RunState.start("r1", "ana", "a", plan));
        store.save(RunState.start("r2", "ana", "b", plan)
                .finished(RunState.Status.DONE, "ok"));
        store.save(RunState.start("r3", "bruno", "c", plan));
        Files.writeString(dir.resolve("r4.json.tmp"), "{");

        assertThat(unfinished(dir)).extracting(RunState::runId)
                .containsExactly("r1", "r3");
        assertThat(unfinished(dir.resolve("none"))).isEmpty();
    }
}
