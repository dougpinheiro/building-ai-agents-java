package acme;

import java.util.Map;
import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.boot.actuate.endpoint.annotation.WriteOperation;
import org.springframework.stereotype.Component;

/** /actuator/rollout: see the rollout, or move the dial. */
// region:endpoint
@Component
@Endpoint(id = "rollout")
public class RolloutEndpoint {

    private final Rollout rollout;

    public RolloutEndpoint(Rollout rollout) {
        this.rollout = rollout;
    }

    @ReadOperation
    public Map<String, Object> state() {
        return Map.of("stable", rollout.stable().label(),
                "canary", rollout.canary() == null ? "none"
                        : rollout.canary().label(),
                "percent", rollout.percent());
    }

    @WriteOperation
    public Map<String, Object> percent(int percent) {
        rollout.setPercent(percent);
        return state();
    }
}
// endregion:endpoint
