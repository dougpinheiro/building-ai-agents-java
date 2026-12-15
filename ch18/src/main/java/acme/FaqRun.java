package acme;

import org.springframework.ai.chat.client.ChatClient;

/** Each handbook question, N runs, with one model. */
public class FaqRun {

    public static void main(String[] args) {
        String model = args.length > 0 ? args[0] : "llama3.2";
        int runs = args.length > 1 ? Integer.parseInt(args[1]) : 3;
        var chat = ChatClient.create(Llama.model(model, 0.2));
        chat.prompt().system(Handbook.TEXT).user("Hello")
                .call().content();  // load the model first
        for (int run = 1; run <= runs; run++) {
            for (var faq : Faq.ALL) {
                var response = chat.prompt().system(Handbook.TEXT)
                        .user(faq.question()).call().chatResponse();
                String answer = response.getResult().getOutput()
                        .getText();
                System.out.printf("%s run=%d right=%b %s | %s | %s%n",
                        model, run, faq.right(answer),
                        Timing.of(response), faq.question(),
                        answer.replace('\n', ' '));
            }
        }
    }
}
