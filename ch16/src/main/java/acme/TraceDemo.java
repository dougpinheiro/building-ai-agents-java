package acme;

import io.opentelemetry.sdk.trace.SdkTracerProvider;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.SpringApplication;

/** One request, and the trace it leaves behind. */
public class TraceDemo {

    public static void main(String[] args) {
        var ctx = SpringApplication.run(SupportApp.class, args);
        var agent = ctx.getBean(SupportAgent.class);
        var recorder = ctx.getBean(TraceRecorder.class);

        String request = args.length > 0 && !args[0].startsWith("--")
                ? args[0]
                : "Order 5100 is late."
                        + " Will you refund the shipping fee?";
        String reply = agent.answer(request);
        ctx.getBean(SdkTracerProvider.class).forceFlush()
                .join(10, TimeUnit.SECONDS);

        recorder.tree(List.of("spring.ai.advisor.name",
                "gen_ai.usage.input_tokens",
                "gen_ai.usage.output_tokens",
                "spring.ai.tool.definition.name",
                "spring.ai.tool.call.arguments",
                "spring.ai.tool.call.result"))
                .forEach(System.out::println);
        System.out.println("REPLY: " + reply);
        ctx.close();
    }
}
