package com.zeeshan.policy;

import static com.zeeshan.policy.RateLimiter.Result.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class RateLimiterTests {

    private final TestClock clock = new TestClock();

    @Test
    void limitsEachVisitorPerMinute() {
        var limiter = new RateLimiter(true, 2, 100, clock);
        assertThat(limiter.tryAcquire("a")).isEqualTo(ALLOWED);
        assertThat(limiter.tryAcquire("a")).isEqualTo(ALLOWED);
        assertThat(limiter.tryAcquire("a")).isEqualTo(VISITOR_LIMIT);
        assertThat(limiter.tryAcquire("b")).isEqualTo(ALLOWED);
        clock.advance(Duration.ofMinutes(1));
        assertThat(limiter.tryAcquire("a")).isEqualTo(ALLOWED);
    }

    @Test
    void limitsTheWholeSitePerDay() {
        var limiter = new RateLimiter(true, 5, 2, clock);
        limiter.tryAcquire("a");
        limiter.tryAcquire("b");
        assertThat(limiter.tryAcquire("c")).isEqualTo(DAILY_LIMIT);
        clock.advance(Duration.ofDays(1));
        assertThat(limiter.tryAcquire("c")).isEqualTo(ALLOWED);
    }

    @Test
    void doesNothingWhenDisabled() {
        var limiter = new RateLimiter(false, 0, 0, clock);
        assertThat(limiter.tryAcquire("a")).isEqualTo(ALLOWED);
    }

    private static class TestClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T10:00:00Z");

        void advance(Duration time) {
            now = now.plus(time);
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
            return this;
        }
    }
}
