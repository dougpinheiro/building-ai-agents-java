package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** Tests FirstCall with a fake model: no Ollama, no key. */
class FirstCallTest {

    /** A stand-in model that records the prompt it receives. */
    static class FakeModel implements ChatModel {
        Prompt received;

        @Override
        public ChatResponse call(Prompt prompt) {
            received = prompt;
            AssistantMessage answer = new AssistantMessage(
                    "Sorry! A colleague will check order 4822.");
            ChatResponseMetadata meta = ChatResponseMetadata
                    .builder().usage(new DefaultUsage(52, 12))
                    .build();
            return new ChatResponse(
                    List.of(new Generation(answer)), meta);
        }
    }

    @Test
    void sendsInstructionsAndReadsTokens() {
        FakeModel model = new FakeModel();
        FirstCall agent = new FirstCall(ChatClient.builder(model));

        FirstCall.Reply reply =
                agent.ask("Order #4822 never arrived!");

        String sent = model.received.getContents();
        assertTrue(sent.contains("support assistant of Acme"));
        assertTrue(sent.contains("Order #4822 never arrived!"));
        assertEquals("Sorry! A colleague will check order 4822.",
                reply.text());
        assertEquals(52, reply.inputTokens());
        assertEquals(12, reply.outputTokens());
    }
}
