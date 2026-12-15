package acme;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** A clock that a test can move forward. */
final class TestClock extends Clock {
    Instant now;

    TestClock(String instant) {
        now = Instant.parse(instant);
    }

    @Override
    public Instant instant() {
        return now;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        var self = this;
        return new Clock() {
            public Instant instant() { return self.now; }
            public ZoneId getZone() { return zone; }
            public Clock withZone(ZoneId z) {
                return self.withZone(z);
            }
        };
    }
}
