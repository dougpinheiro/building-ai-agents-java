package acme;

import org.springframework.ai.chat.client.ChatClient;

/** One request through both Spring AI crews. */
public class SpringDemo {

    public static void main(String[] args) {
        var request = args.length > 0 ? args[0]
                : "Order 4907 arrived broken. What do I do?";
        var model = Llama.model(0.2);
        var chat = ChatClient.create(model);
        var team = new Specialists(chat);

        System.out.println("SEQUENCE: "
                + SpringCrews.sequence(team, request));
        System.out.println("model calls: " + model.calls);

        model.calls.set(0);
        System.out.println("LEAD: "
                + SpringCrews.lead(chat, team, request));
        System.out.println("model calls: " + model.calls);
    }
}
