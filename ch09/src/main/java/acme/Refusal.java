package acme;

import java.util.List;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.GuardrailRefusal;

/** The answer a guard gives instead of the model. */
final class Refusal {

    private Refusal() {
    }

    static ChatClientResponse of(ChatClientRequest request,
                                 String text) {
        var response = ChatResponse.builder()
                .generations(List.of(
                        GuardrailRefusal.generation(text)))
                .build();
        return ChatClientResponse.builder()
                .chatResponse(response)
                .context(request.context())
                .build();
    }
}
