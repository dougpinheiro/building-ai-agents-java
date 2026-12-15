package acme;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import org.springframework.ai.chat.observation.ChatModelObservationContext;
import org.springframework.stereotype.Component;

/** Turns the token counts of every model call into money. */
@Component
public class CostMeter
        implements ObservationHandler<ChatModelObservationContext> {

    private final MeterRegistry meters;

    public CostMeter(MeterRegistry meters) {
        this.meters = meters;
    }

    @Override
    public boolean supportsContext(Observation.Context context) {
        return context instanceof ChatModelObservationContext;
    }

    @Override
    public void onStop(ChatModelObservationContext context) {
        var response = context.getResponse();
        if (response == null) {
            return;  // the call failed: no tokens to count
        }
        String model = response.getMetadata().getModel();
        var usage = response.getMetadata().getUsage();
        var price = Prices.USD.get(model);
        if (price == null) {
            meters.counter("acme.llm.unpriced.calls", "model", model)
                    .increment();
            return;
        }
        meters.counter("acme.llm.cost", "model", model,
                        "currency", "USD")
                .increment(price.cost(usage.getPromptTokens(),
                        usage.getCompletionTokens()));
    }
}
