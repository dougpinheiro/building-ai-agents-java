package acme;

import org.springframework.ai.chat.client.ChatClient;

/** Time to the first words, and to the whole answer. */
public class StreamProbe {

    public static void main(String[] args) {
        String model = args.length > 0 ? args[0] : "llama3.2";
        var chat = ChatClient.create(Llama.model(model, 0.2));
        chat.prompt().system(Handbook.TEXT).user("Hello")
                .call().content();  // load the model first
        for (var q : LatencyProbe.QUESTIONS) {
            long start = System.nanoTime();
            long[] first = {0};
            String answer = chat.prompt().system(Handbook.TEXT)
                    .user(q + " Explain in detail.")
                    .stream().content()
                    .doOnNext(part -> {
                        if (first[0] == 0) {
                            first[0] = System.nanoTime();
                        }
                    })
                    .collectList().block().stream()
                    .reduce("", String::concat);
            long end = System.nanoTime();
            System.out.printf(
                    "first=%d ms whole=%d ms chars=%d | %s%n",
                    (first[0] - start) / 1_000_000,
                    (end - start) / 1_000_000, answer.length(), q);
        }
    }
}
