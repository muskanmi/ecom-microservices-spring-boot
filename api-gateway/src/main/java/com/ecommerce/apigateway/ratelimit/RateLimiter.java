package com.ecommerce.apigateway.ratelimit;

import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Fixed-window counter per key (e.g. client IP + bucket). Simple, in-memory, thread-safe. */
public class RateLimiter {

    private record Window(long startMillis, int count) {
    }

    private final int limit;
    private final long windowMillis;
    private final Clock clock;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    public RateLimiter(int limit, long windowMillis, Clock clock) {
        this.limit = limit;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    /** @return true when the request is allowed, false when the caller is over the limit. */
    public boolean tryAcquire(String key) {
        long now = clock.millis();
        boolean[] allowed = { false };

        windows.compute(key, (k, w) -> {
            if (w == null || now - w.startMillis() >= windowMillis) {
                allowed[0] = true;
                return new Window(now, 1);
            }
            if (w.count() < limit) {
                allowed[0] = true;
                return new Window(w.startMillis(), w.count() + 1);
            }
            return w;
        });

        if (windows.size() > 10_000) {
            windows.entrySet().removeIf(e -> now - e.getValue().startMillis() >= windowMillis);
        }
        return allowed[0];
    }

    public long windowSeconds() {
        return Math.max(1, windowMillis / 1000);
    }
}
