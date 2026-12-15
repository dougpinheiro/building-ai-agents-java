package acme;

/** A 95% interval for a pass rate measured on a few runs. */
final class Wilson {

    private Wilson() {
    }

    /** Low and high bound for passes out of n (Wilson score). */
    static double[] interval(int passes, int n) {
        double z = 1.96;
        double p = (double) passes / n;
        double centre = p + z * z / (2 * n);
        double half = z * Math.sqrt(p * (1 - p) / n
                + z * z / (4.0 * n * n));
        double scale = 1 + z * z / n;
        return new double[] {(centre - half) / scale,
                (centre + half) / scale};
    }
}
