package acme;

import java.util.List;

/** Exercise: roll back a canary that is much slower. */
// region:guard
public final class LatencyGuard {

    static final int MIN_SAMPLES = 20;
    static final double LIMIT = 1.5;

    public static CanaryJudge.Decision decide(List<Long> stableMs,
                                              List<Long> canaryMs) {
        if (stableMs.size() < MIN_SAMPLES
                || canaryMs.size() < MIN_SAMPLES) {
            return CanaryJudge.Decision.HOLD;
        }
        return p95(canaryMs) > LIMIT * p95(stableMs)
                ? CanaryJudge.Decision.ROLLBACK
                : CanaryJudge.Decision.HOLD;
    }

    /** The value that 95% of the samples do not exceed. */
    static long p95(List<Long> ms) {
        long[] sorted = ms.stream().mapToLong(Long::longValue)
                .sorted().toArray();
        int i = (int) Math.ceil(0.95 * sorted.length) - 1;
        return sorted[Math.max(i, 0)];
    }
    // endregion:guard

    private LatencyGuard() {
    }
}
