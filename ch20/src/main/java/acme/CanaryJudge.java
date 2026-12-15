package acme;

/** Compare the canary's bad replies with the stable version's. */
// region:judge
public final class CanaryJudge {

    public enum Decision { HOLD, PROMOTE, ROLLBACK }

    static final int MIN_SAMPLES = 15;
    static final int PROMOTE_AFTER = 60;

    /** bad = suspect replies, hand-offs and errors. */
    public static Decision decide(int stableBad, int stableN,
                                  int canaryBad, int canaryN) {
        if (canaryN < MIN_SAMPLES || stableN < MIN_SAMPLES) {
            return Decision.HOLD;
        }
        double stableRate = (double) stableBad / stableN;
        double[] canary = Wilson.interval(canaryBad, canaryN);
        // Worse even at the low end of its interval: roll back
        if (canary[0] > stableRate) {
            return Decision.ROLLBACK;
        }
        // Enough traffic, and not worse at the high end: promote
        if (canaryN >= PROMOTE_AFTER
                && canary[1] <= stableRate + 0.05) {
            return Decision.PROMOTE;
        }
        return Decision.HOLD;
    }
    // endregion:judge

    private CanaryJudge() {
    }
}
