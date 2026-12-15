package acme;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** One question; the tools live on the MCP server (needs Ollama). */
@SpringBootApplication
public class SupportAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SupportAgentApplication.class, args);
    }

    @Bean
    CommandLineRunner askAboutOrder(SupportAgent agent) {
        return args -> System.out.println(agent.reply("ana",
                "Where is my order 4822? It is late."));
    }
}
