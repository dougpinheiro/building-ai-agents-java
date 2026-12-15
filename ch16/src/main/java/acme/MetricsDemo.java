package acme;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.data.SpanData;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.SpringApplication;

/** Six requests twice: what the metrics and traces tell us. */
public class MetricsDemo {

    static final List<String> REQUESTS = List.of(
            "Where is order 4822?",
            "How many days do I have to return an item?",
            "Order 4907 arrived broken. What do I do?",
            "Order 5100 is late. Will you refund the shipping fee?",
            "Please change the delivery address of order 4822.",
            "Where is order 9999?");

    public static void main(String[] args) {
        var ctx = SpringApplication.run(SupportApp.class, args);
        var agent = ctx.getBean(SupportAgent.class);
        var recorder = ctx.getBean(TraceRecorder.class);
        var tracer = ctx.getBean(SdkTracerProvider.class);
        var meters = ctx.getBean(MeterRegistry.class);

        System.out.println("request                 ms  calls"
                + "  tokens in/out  tools  cost USD");
        for (int round = 1; round <= 2; round++) {
            for (var request : REQUESTS) {
                recorder.clear();
                agent.answer(request);
                tracer.forceFlush().join(10, TimeUnit.SECONDS);
                System.out.println(row(request, recorder.spans));
            }
        }

        System.out.println();
        for (var t : meters.find("gen_ai.client.operation")
                .timers()) {
            print(t);
        }
        for (var t : meters.find("spring.ai.tool").timers()) {
            print(t);
        }
        for (var c : meters.find("gen_ai.client.token.usage")
                .counters()) {
            print(c);
        }
        for (var c : meters.find("acme.llm.cost").counters()) {
            print(c);
        }
        ctx.close();
    }

    /** One request: time, model calls, tokens, tools and cost. */
    static String row(String request, List<SpanData> spans) {
        long ms = 0, in = 0, out = 0, calls = 0, tools = 0;
        for (var s : spans) {
            if (!s.getParentSpanContext().isValid()) {
                ms = (s.getEndEpochNanos() - s.getStartEpochNanos())
                        / 1_000_000;
            }
            if (s.getName().startsWith("chat ")) {
                calls++;
                in += number(s, "gen_ai.usage.input_tokens");
                out += number(s, "gen_ai.usage.output_tokens");
            }
            if (s.getName().startsWith("execute_tool")) {
                tools++;
            }
        }
        double cost = Prices.USD.get("llama3.2").cost(in, out);
        return String.format("%-22.22s %6d %5d %7d/%-5d %5d  %.6f",
                request, ms, calls, in, out, tools, cost);
    }

    static long number(SpanData s, String key) {
        var v = s.getAttributes().get(AttributeKey.stringKey(key));
        return v == null ? 0 : Long.parseLong(v);
    }

    static void print(Timer t) {
        System.out.printf(
                "%s %s: count=%d mean=%.0f ms max=%.0f ms%n",
                t.getId().getName(), tags(t.getId().getTags()),
                t.count(), t.mean(TimeUnit.MILLISECONDS),
                t.max(TimeUnit.MILLISECONDS));
    }

    static void print(Counter c) {
        System.out.printf("%s %s: %.6f%n", c.getId().getName(),
                tags(c.getId().getTags()), c.count());
    }

    static String tags(List<io.micrometer.core.instrument.Tag> tags) {
        return tags.stream()
                .filter(t -> !t.getKey().startsWith("gen_ai.system")
                        && !t.getKey().equals("error"))
                .map(t -> t.getKey() + "=" + t.getValue())
                .toList().toString();
    }
}
