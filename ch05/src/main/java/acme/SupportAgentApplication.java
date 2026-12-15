package acme;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** A two-turn conversation with the real model (needs Ollama). */
@SpringBootApplication
public class SupportAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportAgentApplication.class, args);
    }

    @Bean
    CommandLineRunner converse(SupportChat chat) {
        return args -> {
            System.out.println(chat.reply("ana",
                    "Hi, my order 4822 never arrived."));
            chat.stream("ana", "Which order was I talking about?")
                    .doOnNext(System.out::print)
                    .blockLast();
            System.out.println();
        };
    }
}
