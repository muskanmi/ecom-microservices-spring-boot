package com.ecommerce.apigateway.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.Test;

class RateLimiterTest {

    /** A clock we can move forward by hand. */
    static class MutableClock extends Clock {
        final AtomicLong now = new AtomicLong(1_000_000);

        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return Instant.ofEpochMilli(now.get());
        }

        @Override
        public long millis() {
            return now.get();
        }
    }

    @Test
    void blocksAfterTheLimitInsideOneWindow() {
        RateLimiter limiter = new RateLimiter(3, 60_000, new MutableClock());

        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isTrue();
        assertThat(limiter.tryAcquire("1.1.1.1")).isFalse();
    }

    @Test
    void eachClientHasItsOwnBudget() {
        RateLimiter limiter = new RateLimiter(1, 60_000, new MutableClock());

        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isFalse();
        assertThat(limiter.tryAcquire("b")).isTrue();
    }

    @Test
    void budgetResetsWhenTheWindowPasses() {
        MutableClock clock = new MutableClock();
        RateLimiter limiter = new RateLimiter(1, 60_000, clock);

        assertThat(limiter.tryAcquire("a")).isTrue();
        assertThat(limiter.tryAcquire("a")).isFalse();

        clock.now.addAndGet(60_001);

        assertThat(limiter.tryAcquire("a")).isTrue();
    }
}
