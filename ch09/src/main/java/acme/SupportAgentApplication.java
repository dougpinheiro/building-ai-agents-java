package acme;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SupportAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportAgentApplication.class, args);
    }

    @Bean
    ApplicationRunner askThreeQuestions(SupportAgent agent) {
        return args -> {
            for (String q : new String[] {
                    "Where is my order 4822?",
                    "Write a poem about the sea.",
                    "Can I get money back for 4822?" }) {
                System.out.println("Customer: " + q);
                System.out.println("Agent:    "
                        + agent.reply("ana", q));
            }
        };
    }
}
