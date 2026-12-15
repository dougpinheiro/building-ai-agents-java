package acme;

import io.opentelemetry.api.common.AttributeKey;
import io.opentelemetry.sdk.common.CompletableResultCode;
import io.opentelemetry.sdk.trace.data.SpanData;
import io.opentelemetry.sdk.trace.export.SpanExporter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Component;

/** Keeps finished spans in memory and prints them as a tree. */
@Component
public class TraceRecorder implements SpanExporter {

    final List<SpanData> spans = new ArrayList<>();

    @Override
    public synchronized CompletableResultCode export(
            Collection<SpanData> batch) {
        spans.addAll(batch);
        return CompletableResultCode.ofSuccess();
    }

    // Spans stay in memory: nothing to flush or to close
    @Override
    public CompletableResultCode flush() {
        return CompletableResultCode.ofSuccess();
    }

    @Override
    public CompletableResultCode shutdown() {
        return CompletableResultCode.ofSuccess();
    }

    synchronized void clear() {
        spans.clear();
    }

    /** One line per span, children indented under parents. */
    synchronized List<String> tree(List<String> keys) {
        var lines = new ArrayList<String>();
        spans.stream().filter(s -> !s.getParentSpanContext()
                        .isValid())
                .forEach(root -> print(root, 0, keys, lines));
        return lines;
    }

    private void print(SpanData span, int depth, List<String> keys,
            List<String> lines) {
        long ms = (span.getEndEpochNanos()
                - span.getStartEpochNanos()) / 1_000_000;
        var line = new StringBuilder("  ".repeat(depth))
                .append(span.getName()).append(" ").append(ms)
                .append(" ms");
        for (var key : keys) {
            var value = span.getAttributes()
                    .get(AttributeKey.stringKey(key));
            if (value != null) {
                line.append(" ").append(key.substring(
                        key.lastIndexOf('.') + 1)).append("=")
                        .append(value);
            }
        }
        lines.add(line.toString());
        spans.stream().filter(s -> s.getParentSpanId()
                        .equals(span.getSpanId()))
                .sorted(Comparator.comparingLong(
                        SpanData::getStartEpochNanos))
                .forEach(c -> print(c, depth + 1, keys, lines));
    }
}
