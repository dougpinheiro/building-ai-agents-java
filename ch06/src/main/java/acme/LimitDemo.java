package acme;

import static acme.ScriptedModel.use;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.context.annotation.*;

/** A model that never stops asking (scripted model). */
@EnableAutoConfiguration
@Import({Orders.class, OrderTools.class, SupportAgent.class})
public class LimitDemo {

    @Bean @Primary
    ChatModel stubborn() {
        return new ScriptedModel(
                use("getOrderStatus", "{\"orderId\":\"4822\"}"));
    }

    public static void main(String[] args) {
        var context = SpringApplication.run(LimitDemo.class,
                "--logging.level.root=WARN");
        var model = (ScriptedModel) context.getBean("stubborn");
        var agent = context.getBean(SupportAgent.class);

        var raw = agent.ask("ana", "Where is my order 4822?")
                .getResult();
        System.out.println("Model calls: " + model.received.size());
        System.out.println("Finish reason: "
                + raw.getMetadata().getFinishReason());
        System.out.println("Text: " + raw.getOutput().getText()
                .replace(". ", ".\n  "));
        System.out.println("reply(): "
                + agent.reply("ana", "Where is my order 4822?")
                        .replace(". ", ".\n  "));
        context.close();
    }
}
