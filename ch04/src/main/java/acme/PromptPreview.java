package acme;

import java.util.Map;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.core.io.ClassPathResource;

/** Prints what the model receives, without calling a model. */
public class PromptPreview {

    public static void main(String[] args) {
        PromptTemplate system = new PromptTemplate(
                new ClassPathResource("prompts/triage-system.st"));
        System.out.println("=== system message ===");
        System.out.println(system.render(
                Map.of("company", "Acme Logistics")));

        BeanOutputConverter<Triage> converter =
                new BeanOutputConverter<>(Triage.class);
        System.out.println("=== added to the user message ===");
        System.out.println(converter.getFormat());
    }
}
