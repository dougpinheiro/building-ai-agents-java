package acme;

import acme.Triage.Category;
import acme.Triage.Priority;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

/** Turns a free-text customer message into a Triage record. */
@Service
public class TriageService {

    static final Resource SYSTEM =
            new ClassPathResource("prompts/triage-system.st");

    /** Used when the model's answer cannot be trusted. */
    static final Triage NEEDS_HUMAN = new Triage(Category.OTHER,
            Priority.HIGH, "", "Could not classify; needs a human.");

    private final ChatClient chat;

    public TriageService(ChatClient.Builder builder) {
        // Check every answer against the JSON schema of Triage.
        // On failure, ask again once, with the error attached.
        var validation = StructuredOutputValidationAdvisor.builder()
                .outputType(Triage.class)
                .maxRepeatAttempts(1)
                .build();
        this.chat = builder.defaultAdvisors(validation).build();
    }

    public Triage triage(String message) {
        Triage t;
        try {
            t = chat.prompt()
                    .system(s -> s.text(SYSTEM)
                            .param("company", "Acme Logistics"))
                    .user(message)
                    .call()
                    .entity(Triage.class);
        } catch (RuntimeException e) {
            return NEEDS_HUMAN;
        }
        return checked(t, message);
    }

    /** Java checks what Java can check: never trust, verify. */
    static Triage checked(Triage t, String message) {
        if (t == null || t.category() == null
                || t.priority() == null) {
            return NEEDS_HUMAN;
        }
        String id = t.orderId() == null ? "" : t.orderId();
        if (!id.isEmpty() && !message.contains(id)) {
            id = ""; // the model invented an order number
        }
        return new Triage(t.category(), t.priority(), id,
                t.summary());
    }
}
