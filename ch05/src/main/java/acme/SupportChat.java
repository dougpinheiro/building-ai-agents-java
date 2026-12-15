package acme;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.*;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/** A support conversation with memory, one session per customer. */
@Service
public class SupportChat {

    static final String INSTRUCTIONS =
            "You are the support assistant of Acme Logistics. "
            + "Be polite and brief. Use what the customer said "
            + "earlier in the conversation.";

    private final ChatClient chat;

    public SupportChat(ChatClient.Builder builder,
                       SessionService sessions) {
        var memory = SessionAdvisors.builder(sessions)
                // after 6 turns, keep only the last 3
                .compaction(new TurnCountTrigger(6),
                        WindowCompactionStrategy.builder()
                                .lastTurns(3).build())
                .build();
        this.chat = builder.defaultSystem(INSTRUCTIONS)
                .defaultAdvisors(memory)
                .build();
    }

    /** One turn: the answer arrives in one piece. */
    public String reply(String customerId, String text) {
        return chat.prompt()
                .user(text)
                .advisors(SessionAdvisors.session(customerId))
                .call()
                .content();
    }

    /** One turn: the answer arrives piece by piece. */
    public Flux<String> stream(String customerId, String text) {
        return chat.prompt()
                .user(text)
                .advisors(SessionAdvisors.session(customerId))
                .stream()
                .content();
    }
}
