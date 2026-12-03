package com.hellobizusa.shared;

import java.time.Clock;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Simple in-memory sliding-window limiter (per key, e.g. "chat:" + ip).
 * Good for one instance. When running several instances, swap for a shared store
 * (Postgres, Redis, or Cloudflare rate-limiting rules in front of the API).
 */
@Component
public class RateLimiter {
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();
    private final Clock clock;

    public RateLimiter() { this(Clock.systemUTC()); }
    RateLimiter(Clock clock) { this.clock = clock; }

    /** @return true if allowed; false if the key went over {@code max} calls in {@code windowSeconds}. */
    public boolean tryAcquire(String key, int max, long windowSeconds) {
        long now = clock.millis(), from = now - windowSeconds * 1000;
        Deque<Long> q = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (q) {
            while (!q.isEmpty() && q.peekFirst() < from) q.pollFirst();
            if (q.size() >= max) return false;
            q.addLast(now);
            return true;
        }
    }

    public void check(String key, int max, long windowSeconds) {
        if (!tryAcquire(key, max, windowSeconds)) throw ApiErrors.tooMany("Too many requests. Please try again in a little while.");
    }
}
