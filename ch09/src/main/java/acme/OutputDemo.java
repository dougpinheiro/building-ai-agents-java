package acme;

import static acme.ScriptedModel.say;

import org.springframework.ai.chat.client.ChatClient;

/** The output guard on three answers a model could give. */
public class OutputDemo {

    public static void main(String[] args) {
        String[][] cases = {
            {"Where is order 4822?",
             "Order 4822 is held at the Porto hub because of "
                     + "a carrier strike."},
            {"Order 4822 is late. I want my money back.",
             "I have refunded 25 EUR to your card."},
            {"Where is my parcel?",
             "Order 5170 was delivered and signed by B. Costa."},
            {"Is 5170 one of my orders?",
             "I cannot find order 5170 for your account."},
        };
        for (String[] c : cases) {
            var model = new ScriptedModel(say(c[1]));
            var chat = ChatClient.builder(model)
                    .defaultAdvisors(new OutputGuard(new Orders()))
                    .build();
            String reply = chat.prompt().user(c[0])
                    .advisors(a -> a.param(OutputGuard.CUSTOMER,
                            "ana"))
                    .call().content();
            System.out.println("Ana:   " + c[0]);
            System.out.println("Model: " + c[1]);
            System.out.println("Reply: " + reply);
        }
    }
}
