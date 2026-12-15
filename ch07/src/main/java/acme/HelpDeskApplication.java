package acme;

import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** Loads the help centre, then asks one question (needs Ollama). */
@SpringBootApplication
public class HelpDeskApplication {

    public static void main(String[] args) {
        SpringApplication.run(HelpDeskApplication.class, args);
    }

    @Bean
    CommandLineRunner askOnce(HelpCentre centre, VectorStore store,
                              HelpDesk desk) {
        return args -> {
            store.add(centre.load());   // stable ids: safe to repeat
            var answer = desk.ask("My parcel is a week late.");
            System.out.println(answer.text());
            System.out.println("Sources: " + answer.sources());
        };
    }
}
