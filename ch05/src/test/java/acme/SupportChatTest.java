package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.session.advisor.SessionAdvisors;

class SupportChatTest {

    final ScriptedModel model = new ScriptedModel("A1", "A2", "A3",
            "A4", "A5", "A6", "A7", "A8");
    final SupportChat chat = new SupportChat(
            ChatClient.builder(model),
            new Sessions().sessionService());

    List<Message> lastPrompt() {
        return model.received.get(model.received.size() - 1)
                .getInstructions();
    }

    @Test
    void remembersEarlierTurns() {
        chat.reply("ana", "My order is 4822.");
        chat.reply("ana", "Any news on it?");
        String sent = model.received.get(1).getContents();
        assertTrue(sent.contains("My order is 4822."));
        assertTrue(sent.contains("A1"));
    }

    @Test
    void keepsCustomersApart() {
        chat.reply("ana", "My order is 4822.");
        chat.reply("bruno", "Hello");
        assertEquals(2, lastPrompt().size()); // system + Hello
    }

    @Test
    void keepsTheLastThreeTurnsAfterSeven() {
        for (int turn = 1; turn <= 8; turn++) {
            chat.reply("ana", "message " + turn);
        }
        // system + turns 5, 6, 7 (two messages each) + message 8
        assertEquals(8, lastPrompt().size());
        assertEquals("message 5", lastPrompt().get(1).getText());
    }

    @Test
    void remembersAStreamedAnswer() {
        ScriptedModel m = new ScriptedModel("Order 4822 is late.",
                "OK");
        SupportChat c = new SupportChat(ChatClient.builder(m),
                new Sessions().sessionService());
        c.stream("ana", "Where is 4822?").blockLast();
        c.reply("ana", "Why?");
        assertTrue(m.received.get(1).getContents()
                .contains("Order 4822 is late."));
    }

    @Test
    void refusesACallWithoutASession() {
        var sessions = new Sessions().sessionService();
        ChatClient noId = ChatClient.builder(model)
                .defaultAdvisors(
                        SessionAdvisors.builder(sessions).build())
                .build();
        assertThrows(IllegalStateException.class,
                () -> noId.prompt().user("Hi").call().content());
    }
}
