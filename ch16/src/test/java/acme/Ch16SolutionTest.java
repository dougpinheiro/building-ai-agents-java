package acme;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;

class Ch16SolutionTest {

    @Test
    void theExerciseCountsModelCallsPerRequest() {
        var meters = new SimpleMeterRegistry();
        var registry = ObservationRegistry.create();
        registry.observationConfig().observationHandler(
                new CallsPerRequest(meters, 2));
        for (int calls : new int[] {1, 3}) {
            var request = Observation.start("request", registry);
            try (var scope = request.openScope()) {
                for (int i = 0; i < calls; i++) {
                    // A model call: what CallsPerRequest counts
                    Observation.createNotStarted("chat",
                            () -> ObservabilityTest.call(
                                    "llama3.2", 10, 1), registry)
                            .start().stop();
                }
            }
            request.stop();
        }
        var summary = meters.summary("acme.agent.model.calls");
        assertThat(summary.count()).isEqualTo(2);
        assertThat(summary.max()).isEqualTo(3);
        assertThat(meters.counter("acme.agent.runaway").count())
                .isEqualTo(1);
    }
}
