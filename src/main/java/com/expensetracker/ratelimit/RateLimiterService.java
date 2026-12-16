package com.expensetracker.ratelimit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

@Service
public class RateLimiterService {

    public enum Policy {
        AUTH,
        API
    }

    private record Limit(long capacity, long windowSeconds) {
    }

    private static final int CLEANUP_EVERY_N_CALLS = 1000;

    private final boolean enabled;
    private final Map<Policy, Limit> limits = new EnumMap<>(Policy.class);
    private final long maxWindowNanos;
    private final LongSupplier clock;

    private final ConcurrentMap<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private final AtomicLong calls = new AtomicLong();

    @Autowired
    public RateLimiterService(
            @Value("${app.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.rate-limit.auth.capacity:10}") long authCapacity,
            @Value("${app.rate-limit.auth.window-seconds:60}") long authWindowSeconds,
            @Value("${app.rate-limit.api.capacity:100}") long apiCapacity,
            @Value("${app.rate-limit.api.window-seconds:60}") long apiWindowSeconds) {
        this(enabled, authCapacity, authWindowSeconds, apiCapacity, apiWindowSeconds, System::nanoTime);
    }

    public RateLimiterService(boolean enabled, long authCapacity, long authWindowSeconds,
                              long apiCapacity, long apiWindowSeconds, LongSupplier clock) {
        this.enabled = enabled;
        this.clock = clock;
        limits.put(Policy.AUTH, new Limit(authCapacity, authWindowSeconds));
        limits.put(Policy.API, new Limit(apiCapacity, apiWindowSeconds));
        this.maxWindowNanos = Math.max(authWindowSeconds, apiWindowSeconds) * 1_000_000_000L;
    }

    public RateLimitResult tryConsume(Policy policy, String clientKey) {
        Limit limit = limits.get(policy);
        if (!enabled) {
            return new RateLimitResult(true, limit.capacity(), limit.capacity(), 0);
        }

        long now = clock.getAsLong();
        cleanupIfNeeded(now);

        TokenBucket bucket = buckets.computeIfAbsent(
                policy + ":" + clientKey,
                key -> new TokenBucket(limit.capacity(), limit.windowSeconds(), now));
        return bucket.tryConsume(now);
    }

    private void cleanupIfNeeded(long now) {
        if (calls.incrementAndGet() % CLEANUP_EVERY_N_CALLS != 0) {
            return;
        }
        buckets.entrySet().removeIf(e -> e.getValue().isIdle(now, maxWindowNanos));
    }
}