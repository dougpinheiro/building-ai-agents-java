package acme;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;

/** The one door customers use: POST /api/ask. */
// region:ask
@RestController
public class AskController {

    public record Question(@NotBlank @Size(max = 2000)
                           String text) {
    }

    public record Reply(String answer, long millis) {
    }

    private final SupportAgent agent;

    public AskController(SupportAgent agent) {
        this.agent = agent;
    }

    @PostMapping("/api/ask")
    public Reply ask(@Valid @RequestBody Question question) {
        long start = System.nanoTime();
        String answer = agent.answer(question.text());
        long ms = (System.nanoTime() - start) / 1_000_000;
        return new Reply(answer, ms);
    }
    // endregion:ask

    // region:down
    // The model server is down or failing: say so, at once
    @ExceptionHandler({ResourceAccessException.class,
            TransientAiException.class})
    public ResponseEntity<Reply> modelDown(Exception e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header("Retry-After", "30")
                .body(new Reply(SupportAgent.HANDOFF, 0));
    }
    // endregion:down
}
