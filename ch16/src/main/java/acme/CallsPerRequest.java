package acme;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationView;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.ai.chat.observation.ChatModelObservationContext;

/** Solution to the exercise: model calls per request. */
public class CallsPerRequest
        implements ObservationHandler<Observation.Context> {

    private final MeterRegistry meters;
    private final int limit;

    public CallsPerRequest(MeterRegistry meters, int limit) {
        this.meters = meters;
        this.limit = limit;
    }

    @Override
    public boolean supportsContext(Observation.Context context) {
        return true;
    }

    @Override
    public void onStart(Observation.Context context) {
        if (context.getParentObservation() == null) {
            context.put(AtomicInteger.class, new AtomicInteger());
        } else if (context instanceof ChatModelObservationContext) {
            AtomicInteger calls = root(context)
                    .getContextView().get(AtomicInteger.class);
            if (calls != null) {
                calls.incrementAndGet();
            }
        }
    }

    @Override
    public void onStop(Observation.Context context) {
        AtomicInteger calls = context.get(AtomicInteger.class);
        if (context.getParentObservation() != null || calls == null) {
            return;
        }
        meters.summary("acme.agent.model.calls")
                .record(calls.get());
        if (calls.get() > limit) {
            meters.counter("acme.agent.runaway").increment();
        }
    }

    private static ObservationView root(Observation.Context c) {
        ObservationView view = c.getParentObservation();
        while (view.getContextView().getParentObservation() != null) {
            view = view.getContextView().getParentObservation();
        }
        return view;
    }
}
