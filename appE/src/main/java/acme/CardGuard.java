package acme;

import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.CallAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisor;
import org.springframework.ai.chat.client.advisor.api.StreamAdvisorChain;
import org.springframework.core.Ordered;
import reactor.core.publisher.Flux;

// region:advisor
/** An advisor for .call() and .stream(): it edits the request. */
public class CardGuard implements CallAdvisor, StreamAdvisor {

    @Override
    public ChatClientResponse adviseCall(ChatClientRequest request,
                                         CallAdvisorChain chain) {
        return chain.nextCall(clean(request));
    }

    @Override
    public Flux<ChatClientResponse> adviseStream(
            ChatClientRequest request, StreamAdvisorChain chain) {
        return chain.nextStream(clean(request));
    }

    private static ChatClientRequest clean(ChatClientRequest r) {
        var prompt = r.prompt().augmentUserMessage(m -> m.mutate()
                .text(m.getText().replaceAll(
                        "\\b\\d(?:[ -]?\\d){12,18}\\b",
                        "[number removed]"))
                .build());
        return r.mutate().prompt(prompt).build();
    }

    @Override
    public String getName() {
        return "CardGuard";
    }

    @Override
    public int getOrder() {
        // lower runs first; before memory and tool calling
        return Ordered.HIGHEST_PRECEDENCE + 100;
    }
}
// endregion:advisor
