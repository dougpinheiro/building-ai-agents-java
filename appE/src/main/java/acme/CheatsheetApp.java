package acme;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.DefaultSessionService;
import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Runs each recipe once against the local model. */
@SpringBootApplication
public class CheatsheetApp {

    public static void main(String[] args) {
        SpringApplication.run(CheatsheetApp.class, args);
    }

    @Bean
    CommandLineRunner run(ChatClient.Builder builder) {
        return args -> {
            var chat = builder.clone()
                    .defaultAdvisors(new CardGuard()).build();
            show("ask", () -> Recipes.ask(chat,
                    "In one sentence: can I change my delivery address?"));
            show("askWith", () -> Recipes.askWith(chat, "llama3.2:1b",
                    "Say hello in five words."));
            show("triage", () -> Recipes.triage(chat,
                    "My order 4822 has not arrived yet."));
            show("withTools", () -> Recipes.withTools(chat,
                    new Tools(), "C-17", "Where is my order 4822?"));
            var sessions = DefaultSessionService.builder()
                    .sessionRepository(
                            InMemorySessionRepository.builder().build())
                    .build();
            var memory = Recipes.withMemory(builder.clone(), sessions);
            show("turn 1", () -> Recipes.turn(memory, "C-17/1",
                    "My name is Ana. Reply in one sentence."));
            show("turn 2", () -> Recipes.turn(memory, "C-17/1",
                    "What is my name?"));
            show("stream", () -> {
                long t0 = System.nanoTime();
                var first = new long[] {0};
                var text = String.join("", Recipes.stream(chat,
                        "In two sentences: how do returns work?")
                        .doOnNext(s -> {
                            if (first[0] == 0) {
                                first[0] = System.nanoTime();
                            }
                        }).collectList().block());
                return text + "\n  (first piece after "
                        + (first[0] - t0) / 1_000_000 + " ms)";
            });
            show("card", () -> Recipes.ask(chat,
                    "Repeat exactly: my card is 4111 1111 1111 1111"));
        };
    }

    static void show(String name, java.util.concurrent.Callable<?> c)
            throws Exception {
        long t0 = System.nanoTime();
        Object out = c.call();
        System.out.printf("== %s (%.1f s)%n%s%n", name,
                (System.nanoTime() - t0) / 1e9, out);
    }
}
