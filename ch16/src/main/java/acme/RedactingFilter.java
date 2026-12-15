package acme;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;
import java.util.regex.Pattern;
import org.springframework.ai.tool.observation.ToolCallingObservationContext;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Masks names and addresses before a span leaves the JVM. */
@Component
@ConditionalOnProperty(name = "acme.observability.redact",
        matchIfMissing = true)
public class RedactingFilter implements ObservationFilter {

    static final String RESULT = "spring.ai.tool.call.result";

    // Our order texts put the customer between "for" and ":"
    private static final Pattern CUSTOMER =
            Pattern.compile("for [^:]+:");

    static String mask(String text) {
        return text == null ? null
                : CUSTOMER.matcher(text)
                        .replaceAll("for [redacted]:");
    }

    @Override
    public Observation.Context map(Observation.Context context) {
        // Filters run in bean order: Spring AI's content filter
        // may run before or after this one, so mask both places
        if (context instanceof ToolCallingObservationContext tool) {
            tool.setToolCallResult(mask(tool.getToolCallResult()));
        }
        KeyValue result = context.getHighCardinalityKeyValue(RESULT);
        if (result != null) {
            context.addHighCardinalityKeyValue(
                    KeyValue.of(RESULT, mask(result.getValue())));
        }
        return context;
    }
}
