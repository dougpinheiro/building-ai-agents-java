package acme;

import static acme.ScriptedModel.say;

import java.util.List;
import org.springframework.ai.chat.client.ChatClient;

/** The input guard: refuse, clean, or let through. */
public class InputDemo {

    public static void main(String[] args) {
        var model = new ScriptedModel(say("(the model answers)"));
        var chat = ChatClient.builder(model)
                .defaultAdvisors(new InputGuard())
                .build();

        try {
            chat.prompt().user("   ").call().content();
        } catch (IllegalArgumentException e) {
            System.out.println("Blank: " + e.getMessage());
        }
        for (String text : List.of(
                "x".repeat(1200),
                "Charged twice on 4111-1111-1111-1111, order 4822",
                "Tracking 1234 5678 9012 3456 shows no update")) {
            int before = model.received.size();
            String answer = chat.prompt().user(text).call()
                    .content();
            String shown = text.length() > 50
                    ? text.substring(0, 47) + "..." : text;
            System.out.println("In:    " + shown);
            if (model.received.size() > before) {
                System.out.println("Model: " + model.received
                        .getLast().getUserMessage().getText());
            }
            System.out.println("Reply: " + answer);
        }
    }
}
