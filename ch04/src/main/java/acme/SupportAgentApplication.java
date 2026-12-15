package acme;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Triage of one message with the real model (needs Ollama). */
@SpringBootApplication
public class SupportAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportAgentApplication.class, args);
    }

    @Bean
    CommandLineRunner triageOnce(TriageService service) {
        return args -> System.out.println(service.triage(
                "Order #4822 never arrived and I need it by Friday!"));
    }
}
