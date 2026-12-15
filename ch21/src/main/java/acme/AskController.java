package acme;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;

/** POST /api/ask: one customer turn in, one reply out. */
@RestController
public class AskController {

    private static final Logger log =
            LoggerFactory.getLogger(AskController.class);

    public record Question(@Size(max = 64) String conversationId,
                           @NotBlank @Size(max = 2000) String text) {
    }

    public record Reply(String answer, String conversationId,
                        String version, long millis) {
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

    // region:ask
    // In production the customer id comes from the signed-in
    // user (Spring Security), never from the request body
    @PostMapping("/api/ask")
    public ResponseEntity<Reply> ask(
            @RequestHeader("X-Customer-Id") String customerId,
            @Valid @RequestBody Question question) {
        String conversation = question.conversationId() == null
                ? UUID.randomUUID().toString()
                : question.conversationId();
        AgentVersion v = rollout.choose(customerId);
        long start = System.nanoTime();
        SupportAgent.Answer answer;
        try {
            answer = agent.answer(new SupportAgent.Turn(customerId,
                    conversation, question.text()), v);
        } catch (RuntimeException e) {
            metrics.record(v, "error", since(start));
            throw e;
        }
        metrics.record(v, answer.outcome(), since(start));
        // One line per turn: who, which version, what happened
        log.info("customer={} conversation={} version={} outcome={} "
                + "trace={}", customerId, conversation, v.label(),
                answer.outcome(), answer.trace());
        return ResponseEntity.ok()
                .header("X-Agent-Version", v.label())
                .body(new Reply(answer.text(), conversation,
                        v.label(), since(start).toMillis()));
    }

    // endregion:ask

    private static Duration since(long start) {
        return Duration.ofNanos(System.nanoTime() - start);
    }

    // Chapter 19: the model server is down; say so at once
    @ExceptionHandler({ResourceAccessException.class,
            TransientAiException.class})
    public ResponseEntity<Reply> modelDown(Exception e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header("Retry-After", "30")
                .body(new Reply(SupportAgent.HANDOFF, null, null, 0));
    }
}
