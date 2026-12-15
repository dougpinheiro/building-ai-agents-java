package acme;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

/** Solution to the exercise: today's spending, reset each day. */
class DailyBudget implements Spending {

    static final ZoneId LISBON = ZoneId.of("Europe/Lisbon");

    private final double limitUsd;
    private final Clock clock;
    private LocalDate day;
    private double spent;

    DailyBudget(double limitUsd, Clock clock) {
        this.limitUsd = limitUsd;
        this.clock = clock;
        this.day = LocalDate.now(clock.withZone(LISBON));
    }

    synchronized void add(double usd) {
        rollOver();
        spent += usd;
    }

    @Override
    public synchronized boolean overSoftLimit() {
        rollOver();
        return spent >= 0.8 * limitUsd;
    }

    @Override
    public synchronized boolean overHardLimit() {
        rollOver();
        return spent >= limitUsd;
    }

    // A new day in Lisbon starts with nothing spent
    private void rollOver() {
        LocalDate today = LocalDate.now(clock.withZone(LISBON));
        if (!today.equals(day)) {
            day = today;
            spent = 0;
        }
    }
}
