package acme;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Exercise: load the model before the first customer comes. */
// region:warmup
@Component
@ConditionalOnProperty(name = "acme.agent.warmup",
        havingValue = "true")
public class Warmup implements ApplicationRunner {

    private static final Logger log =
            LoggerFactory.getLogger(Warmup.class);
    private final ChatModel model;

    public Warmup(ChatModel model) {
        this.model = model;
    }

    // Readiness stays REFUSING_TRAFFIC until runners finish
    @Override
    public void run(ApplicationArguments args) {
        long start = System.nanoTime();
        try {
            model.call("Reply with the word ready.");
            log.info("Model warm after {} ms",
                    (System.nanoTime() - start) / 1_000_000);
        } catch (RuntimeException e) {
            // Start anyway; the ollama check reports the problem
            log.warn("Warm-up failed: {}", e.toString());
        }
    }
}
// endregion:warmup
