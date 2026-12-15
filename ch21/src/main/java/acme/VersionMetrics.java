package acme;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import org.springframework.stereotype.Component;

/** Every reply is counted under the version that wrote it. */
// region:metrics
@Component
public class VersionMetrics {

    private final MeterRegistry registry;

    public VersionMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /** outcome: answered, blocked, handoff or error */
    public void record(AgentVersion v, String outcome,
                       Duration took) {
        registry.counter("acme.agent.replies",
                "version", v.prompt().id(), "model", v.model(),
                "outcome", outcome).increment();
        Timer.builder("acme.agent.latency")
                .tag("version", v.prompt().id())
                .tag("model", v.model())
                .publishPercentiles(0.95)
                .register(registry).record(took);
    }
}
// endregion:metrics
