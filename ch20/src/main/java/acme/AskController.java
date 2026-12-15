package acme;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;

/** POST /api/ask: the rollout picks the version that answers. */
// region:ask
@RestController
public class AskController {

    public record Question(@NotBlank @Size(max = 64)
                           String customerId,
                           @NotBlank @Size(max = 2000)
                           String text) {
    }

    public record Reply(String answer, String version,
                        long millis) {
    }

    private final SupportAgent agent;
    private final Rollout rollout;
    private final VersionMetrics metrics;

    public AskController(SupportAgent agent, Rollout rollout,
                         VersionMetrics metrics) {
        this.agent = agent;
        this.rollout = rollout;
        this.metrics = metrics;
    }

    @PostMapping("/api/ask")
    public ResponseEntity<Reply> ask(
            @Valid @RequestBody Question question) {
        AgentVersion v = rollout.choose(question.customerId());
        long start = System.nanoTime();
        String answer;
        try {
            answer = agent.answer(question.text(), v);
        } catch (RuntimeException e) {
            metrics.record(v, "error", since(start));
            throw e;
        }
        metrics.record(v, outcome(answer), since(start));
        // The version travels with the answer, into every log
        return ResponseEntity.ok()
                .header("X-Agent-Version", v.label())
                .body(new Reply(answer, v.label(),
                        since(start).toMillis()));
    }

    static String outcome(String answer) {
        if (SupportAgent.HANDOFF.equals(answer)) {
            return "handoff";
        }
        return ReplyCheck.suspect(answer) == null ? "answered"
                : "suspect";
    }

    private static Duration since(long start) {
        return Duration.ofNanos(System.nanoTime() - start);
    }
    // endregion:ask

    // region:down
    // The model server is down or failing: say so, at once
    @ExceptionHandler({ResourceAccessException.class,
            TransientAiException.class})
    public ResponseEntity<Reply> modelDown(Exception e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header("Retry-After", "30")
                .body(new Reply(SupportAgent.HANDOFF, null, 0));
    }
    // endregion:down
}
