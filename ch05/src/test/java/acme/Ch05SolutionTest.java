package acme;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;

/** Exercise solution: a customer asks us to forget them. */
class Ch05SolutionTest {

    /** Deletes everything stored for this customer. */
    static void forget(SessionService sessions, String customerId) {
        if (sessions.findById(customerId) != null) {
            sessions.delete(customerId);
        }
    }

    @Test
    void forgetsOneCustomerOnly() {
        ScriptedModel model = new ScriptedModel("OK");
        SessionService sessions = new Sessions().sessionService();
        SupportChat chat =
                new SupportChat(ChatClient.builder(model), sessions);
        chat.reply("ana", "My order is 4822.");
        chat.reply("bruno", "My order is 5170.");

        forget(sessions, "ana");
        forget(sessions, "nobody");          // must not fail

        chat.reply("ana", "Hello again");
        chat.reply("bruno", "Any news?");
        int ana = model.received.get(2).getInstructions().size();
        int bruno = model.received.get(3).getInstructions().size();
        System.out.println("PASS ana sends " + ana
                + " messages, bruno sends " + bruno);
        assertEquals(2, ana);   // system + "Hello again"
        assertEquals(4, bruno); // his first turn is still there
    }
}
