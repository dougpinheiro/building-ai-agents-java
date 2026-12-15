package acme;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.*;

/** What the model receives, with and without context. */
@EnableAutoConfiguration
@Import({HelpCentre.class, HelpDesk.class})
public class AnswerDemo {

    @Bean @Primary
    ChatModel scripted() {
        return new ScriptedModel("(scripted answer)");
    }

    public static void main(String[] args) {
        var context = SpringApplication.run(AnswerDemo.class,
                "--logging.level.root=WARN");
        var desk = context.getBean(HelpDesk.class);
        var model = (ScriptedModel) context.getBean("scripted");
        String[] questions = {
            "My parcel is a week late, what now?",
            "What's the weather in Lisbon tomorrow?",
            "Can I post a phone battery to Funchal?",
        };
        for (String q : questions) {
            var answer = desk.ask(q);
            var all = model.received;
            var prompt = all.get(all.size() - 1);
            System.out.println("=== " + q);
            System.out.println("Sources: " + answer.sources().size());
            for (String s : answer.sources()) {
                System.out.println("  " + s);
            }
            System.out.println("User message sent to the model:");
            String text = prompt.getUserMessage().getText();
            System.out.println(wrap(text));
        }
        context.close();
    }

    /** Breaks long lines so that they fit on a book page. */
    static String wrap(String text) {
        var out = new StringBuilder();
        for (String line : text.strip().split("\n")) {
            var row = new StringBuilder();
            for (String word : line.split(" ")) {
                if (row.length() + word.length() > 64) {
                    out.append(row.toString().stripTrailing())
                            .append("\n");
                    row.setLength(0);
                }
                row.append(word).append(" ");
            }
            out.append(row.toString().stripTrailing()).append("\n");
        }
        return out.toString().stripTrailing();
    }
}
