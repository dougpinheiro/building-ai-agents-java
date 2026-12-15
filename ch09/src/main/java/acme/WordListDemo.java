package acme;

import static acme.ScriptedModel.say;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.model.GuardrailRefusal;

/** Spring AI's word-list guard: what it catches and misses. */
public class WordListDemo {

    public static void main(String[] args) {
        var model = new ScriptedModel(say("(the model answers)"));
        var chat = ChatClient.builder(model)
                .defaultAdvisors(SafeGuardAdvisor.builder()
                        .sensitiveWords(List.of("card"))
                        .build())
                .build();

        for (String text : List.of(
                "My card is 4111 1111 1111 1111",
                "My Visa is 4111 1111 1111 1111",
                "Can I pay for delivery by card?")) {
            var response = chat.prompt().user(text).call()
                    .chatResponse();
            System.out.println(text);
            System.out.println("  refused: "
                    + GuardrailRefusal.isRefusal(response));
            System.out.println("  answer:  "
                    + response.getResult().getOutput().getText());
        }
        System.out.println("Model calls: " + model.received.size());
    }
}
