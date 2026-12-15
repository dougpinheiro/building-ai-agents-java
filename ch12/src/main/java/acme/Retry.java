package acme;

import java.util.function.Supplier;

/** Try again, waiting longer each time, but only when it helps. */
public final class Retry {

    /** A failure that may go away: a timeout, a busy service. */
    public static class Transient extends RuntimeException {
        public Transient(String message) {
            super(message);
        }
    }

    private Retry() {
    }

    public static <T> T call(Supplier<T> action, int attempts,
                             long firstWaitMillis,
                             StringBuilder log) {
        long wait = firstWaitMillis;
        for (int i = 1; ; i++) {
            try {
                return action.get();
            } catch (Transient e) {
                if (i == attempts) {
                    throw e;
                }
                log.append("attempt ").append(i).append(" failed: ")
                        .append(e.getMessage()).append("; wait ")
                        .append(wait).append(" ms\n");
                sleep(wait);
                wait *= 2;
            }
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
