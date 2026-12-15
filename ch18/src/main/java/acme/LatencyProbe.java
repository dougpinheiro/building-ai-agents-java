package acme;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.ai.chat.client.ChatClient;

/** Cold start, prompt layout and output length, measured. */
public class LatencyProbe {

    static final List<String> QUESTIONS = List.of(
            "How long does standard delivery take to Madeira?",
            "Can I change my delivery address?",
            "My order is 5 days late. What happens?",
            "Can I return opened software?",
            "How do I report a damaged item?",
            "Do you accept MB WAY?",
            "When is support open?",
            "Is express delivery available?",
            "Who handles warranty claims?",
            "Can you change the name on my invoice?");

    public static void main(String[] args) throws Exception {
        String model = args.length > 0 ? args[0] : "llama3.2";
        var chat = ChatClient.create(Llama.model(model, 0.2));

        unload(model);
        System.out.println("COLD " + ask(chat, Handbook.TEXT,
                QUESTIONS.get(0)));
        System.out.println("WARM " + ask(chat, Handbook.TEXT,
                QUESTIONS.get(0)));

        for (var q : QUESTIONS) {
            System.out.println("STABLE "
                    + ask(chat, Handbook.TEXT, q));
        }
        for (var q : QUESTIONS) {
            // A changing first line: the prefix differs every time
            String head = "Request " + UUID.randomUUID() + " at "
                    + Instant.now() + "\n";
            System.out.println("CHANGING " + ask(chat,
                    head + Handbook.TEXT, q));
        }
        for (var q : QUESTIONS) {
            System.out.println("LONG " + ask(chat, Handbook.TEXT,
                    q + " Explain in detail, with all the rules"
                            + " that apply."));
        }
    }

    static Timing ask(ChatClient chat, String system, String q) {
        return Timing.of(chat.prompt().system(system).user(q)
                .call().chatResponse());
    }

    /** Ask Ollama to drop the model from memory now. */
    static void unload(String model) throws Exception {
        var body = "{\"model\":\"" + model + "\",\"keep_alive\":0}";
        var request = HttpRequest.newBuilder(URI.create(
                        "http://localhost:11434/api/generate"))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpClient.newHttpClient().send(request,
                HttpResponse.BodyHandlers.discarding());
        Thread.sleep(2000);
    }
}
