package acme;

import java.util.Map;
import org.springframework.ai.chat.client.ChatClient;

import static org.springframework.ai.chat.client.AdvisorParams
        .ENABLE_NATIVE_STRUCTURED_OUTPUT;

/** Routing: classify first, then let a specialist answer. */
public class SupportRouter {

    public enum Route { DELIVERY, RETURNS, BILLING, OTHER }

    public record Choice(Route route) {}

    static final String CLASSIFY = "Classify the customer's "
            + "message for Acme Logistics. DELIVERY: where a "
            + "parcel is, delays, addresses. RETURNS: sending "
            + "items back, damaged items. BILLING: invoices, "
            + "charges, payments. OTHER: anything else.";

    /** The same rules, with examples that are not in the test. */
    static final String CLASSIFY_WITH_EXAMPLES = CLASSIFY
            + "\nExamples:\n"
            + "\"My box never came\" -> DELIVERY\n"
            + "\"The lamp is cracked\" -> RETURNS\n"
            + "\"I need a receipt for my company\" -> BILLING\n"
            + "\"What does this extra charge mean?\" -> BILLING\n"
            + "\"Are you open on Sunday?\" -> OTHER";

    static final Map<Route, String> SPECIALISTS = Map.of(
            Route.DELIVERY, "You answer delivery questions for "
                    + "Acme Logistics. Ask for the order number "
                    + "if it is missing.",
            Route.RETURNS, "You explain Acme's returns: 30 days, "
                    + "free label, refund after the item arrives.",
            Route.BILLING, "You answer billing questions. Never "
                    + "change or promise amounts; offer a ticket.");

    static final String HANDOFF = "Thank you. A person from our "
            + "team will reply soon.";

    private final ChatClient chat;
    private final String instructions;

    public SupportRouter(ChatClient chat, String instructions) {
        this.chat = chat;
        this.instructions = instructions;
    }

    public Route classify(String message) {
        try {
            Choice c = chat.prompt().system(instructions)
                    .user(message)
                    .advisors(ENABLE_NATIVE_STRUCTURED_OUTPUT)
                    .call().entity(Choice.class);
            return c == null || c.route() == null
                    ? Route.OTHER : c.route();
        } catch (RuntimeException e) {
            return Route.OTHER;     // unreadable: a person decides
        }
    }

    public String answer(String message) {
        Route route = classify(message);
        if (route == Route.OTHER) {
            return HANDOFF;         // no model call at all
        }
        return chat.prompt().system(SPECIALISTS.get(route))
                .user(message).call().content();
    }
}
