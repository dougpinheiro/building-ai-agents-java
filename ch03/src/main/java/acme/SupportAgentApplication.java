package acme;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Starts Spring Boot and asks the model one question. */
@SpringBootApplication
public class SupportAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportAgentApplication.class, args);
    }

    @Bean
    CommandLineRunner askOnce(FirstCall agent) {
        return args -> {
            FirstCall.Reply reply =
                    agent.ask("Order #4822 never arrived!");
            System.out.println("Model reply: " + reply.text());
            System.out.println("Input tokens:  "
                    + reply.inputTokens());
            System.out.println("Output tokens: "
                    + reply.outputTokens());
        };
    }
}
