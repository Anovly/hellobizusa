package com.hellobizusa.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class RateLimiterTest {
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final Clock clock = new Clock() {
        public ZoneOffset getZone() { return ZoneOffset.UTC; }
        public Clock withZone(java.time.ZoneId zone) { return this; }
        public Instant instant() { return Instant.ofEpochMilli(now.get()); }
        public long millis() { return now.get(); }
    };

    @Test
    void allowsUpToMaxThenBlocksUntilWindowPasses() {
        RateLimiter limiter = new RateLimiter(clock);
        assertThat(limiter.tryAcquire("k", 2, 60)).isTrue();
        assertThat(limiter.tryAcquire("k", 2, 60)).isTrue();
        assertThat(limiter.tryAcquire("k", 2, 60)).isFalse();
        assertThat(limiter.tryAcquire("other", 2, 60)).isTrue();   // keys are independent
        now.addAndGet(61_000);
        assertThat(limiter.tryAcquire("k", 2, 60)).isTrue();
    }

    @Test
    void checkThrows429() {
        RateLimiter limiter = new RateLimiter(clock);
        limiter.check("x", 1, 60);
        assertThatThrownBy(() -> limiter.check("x", 1, 60))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("429");
    }
}
