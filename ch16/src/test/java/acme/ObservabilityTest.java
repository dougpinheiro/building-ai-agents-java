package acme;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.SimpleSpanProcessor;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;

class ObservabilityTest {

    static ChatModelObservationContext call(String model, int in,
            int out) {
        var context = ChatModelObservationContext.builder()
                .prompt(new Prompt("hi")).provider("ollama").build();
        context.setResponse(new ChatResponse(List.of(),
                ChatResponseMetadata.builder().model(model)
                        .usage(new DefaultUsage(in, out)).build()));
        return context;
    }

    @Test
    void theCostMeterTurnsTokensIntoMoney() {
        var meters = new SimpleMeterRegistry();
        var meter = new CostMeter(meters);
        meter.onStop(call("llama3.2", 1_000_000, 0));
        meter.onStop(call("llama3.2", 0, 1_000_000));
        assertThat(meters.counter("acme.llm.cost", "model",
                "llama3.2", "currency", "USD").count())
                .isEqualTo(0.50);
    }

    @Test
    void aModelWithNoPriceIsCountedNotIgnored() {
        var meters = new SimpleMeterRegistry();
        new CostMeter(meters).onStop(call("new-model", 500, 50));
        assertThat(meters.counter("acme.llm.unpriced.calls",
                "model", "new-model").count()).isEqualTo(1);
        assertThat(meters.find("acme.llm.cost").counter()).isNull();
    }

    @Test
    void theFilterMasksTheCustomerInEitherOrder() {
        var tool = ToolCallingObservationContext.builder()
                .toolDefinition(ToolDefinition.builder()
                        .name("getOrder").description("d")
                        .inputSchema("{}").build())
                .toolCallArguments("{\"orderId\":\"5100\"}")
                .toolCallResult(Orders.describe("5100")).build();
        new RedactingFilter().map(tool);
        assertThat(tool.getToolCallResult()).isEqualTo(
                "Order 5100 for [redacted]: IN_TRANSIT, DHL,"
                        + " expected 2026-12-05, now 6 days late.");

        var late = new Observation.Context();
        late.addHighCardinalityKeyValue(io.micrometer.common.KeyValue
                .of(RedactingFilter.RESULT, Orders.describe("4907")));
        new RedactingFilter().map(late);
        assertThat(late.getHighCardinalityKeyValue(
                RedactingFilter.RESULT).getValue())
                .doesNotContain("Rui Costa", "Boavista");
    }

    @Test
    void aPatternMasksMoreThanNames() {
        // Seen in a run: the policy agent's text matched too
        assertThat(RedactingFilter.mask(
                "The process for initiating a return: send it back"))
                .isEqualTo("The process for [redacted]: send it back");
    }

    @Test
    void theRecorderPrintsChildrenUnderTheirParent() {
        var recorder = new TraceRecorder();
        var tracer = SdkTracerProvider.builder()
                .addSpanProcessor(
                        SimpleSpanProcessor.create(recorder))
                .build().get("test");
        var root = tracer.spanBuilder("chat_client").startSpan();
        try (var scope = root.makeCurrent()) {
            tracer.spanBuilder("chat llama3.2").startSpan()
                    .setAttribute("gen_ai.usage.input_tokens", "188")
                    .end();
        }
        root.end();
        var lines = recorder.tree(
                List.of("gen_ai.usage.input_tokens"));
        assertThat(lines).hasSize(2);
        assertThat(lines.get(0)).startsWith("chat_client ");
        assertThat(lines.get(1)).startsWith("  chat llama3.2")
                .endsWith("input_tokens=188");
    }
}
