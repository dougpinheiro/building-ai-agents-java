package acme;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.CRC32;

/** Which version answers a customer: stable, or the canary. */
// region:rollout
public class Rollout {

    private final AgentVersion stable;
    private final AgentVersion canary;
    private final AtomicInteger percent;

    public Rollout(AgentVersion stable, AgentVersion canary,
                   int percent) {
        this.stable = stable;
        this.canary = canary;
        this.percent = new AtomicInteger(check(percent));
    }

    // The same customer always gets the same version
    public AgentVersion choose(String customerId) {
        var crc = new CRC32();
        crc.update(customerId.getBytes(StandardCharsets.UTF_8));
        boolean inCanary = crc.getValue() % 100 < percent.get();
        return inCanary && canary != null ? canary : stable;
    }

    /** 0 is the kill switch: everyone back on stable at once. */
    public void setPercent(int p) {
        percent.set(check(p));
    }
    // endregion:rollout

    public int percent() {
        return percent.get();
    }

    public AgentVersion stable() {
        return stable;
    }

    public AgentVersion canary() {
        return canary;
    }

    private static int check(int p) {
        if (p < 0 || p > 100) {
            throw new IllegalArgumentException("percent " + p);
        }
        return p;
    }
}
