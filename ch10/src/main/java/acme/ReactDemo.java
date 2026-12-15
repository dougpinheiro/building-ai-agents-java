package acme;

import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;

/** Three questions through our own loop, with llama3.2. */
public class ReactDemo {

    static OllamaChatModel llama(double temperature) {
        return ollama("llama3.2", temperature);
    }

    static OllamaChatModel ollama(String name, double temperature) {
        return OllamaChatModel.builder()
                .ollamaApi(OllamaApi.builder().build())
                .options(OllamaChatOptions.builder()
                        .model(name)
                        .temperature(temperature).build())
                .build();
    }

    public static void main(String[] args) {
        var orders = new Orders();
        var agent = new ReactAgent(llama(0.2),
                ReactAgent.INSTRUCTIONS, 5,
                new OrderTools(orders), new OrderList(orders));
        for (String q : new String[] {
                "Where is my order 4822?",
                "Which of my orders are late?",
                "Order 4822 is late. Open a ticket for a refund." }) {
            var run = agent.run("ana", q);
            System.out.println("Ana: " + q);
            for (var s : run.steps()) {
                System.out.println("  " + s.number() + ". "
                        + s.tool() + " " + s.arguments());
                System.out.println("     -> " + s.result());
            }
            System.out.printf("  %s after %d model calls, %.1f s%n",
                    run.stop(), run.modelCalls(),
                    run.millis() / 1000.0);
            System.out.println("Agent: " + run.answer());
            System.out.println();
        }
    }
}
