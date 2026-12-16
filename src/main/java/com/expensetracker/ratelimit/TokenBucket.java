package com.expensetracker.ratelimit;

final class TokenBucket {

    private final long capacity;
    private final double nanosPerToken;
    private double tokens;
    private long lastRefill;

    TokenBucket(long capacity, long windowSeconds, long now) {
        this.capacity = capacity;
        this.nanosPerToken = (windowSeconds * 1_000_000_000d) / capacity;
        this.tokens = capacity;
        this.lastRefill = now;
    }

    synchronized RateLimitResult tryConsume(long now) {
        long elapsed = Math.max(0, now - lastRefill);
        tokens = Math.min(capacity, tokens + elapsed / nanosPerToken);
        lastRefill = now;

        if (tokens >= 1.0) {
            tokens -= 1.0;
            return new RateLimitResult(true, capacity, (long) Math.floor(tokens), 0);
        }

        long retryAfter = (long) Math.ceil((1.0 - tokens) * nanosPerToken / 1_000_000_000d);
        return new RateLimitResult(false, capacity, 0, Math.max(1, retryAfter));
    }

    synchronized boolean isIdle(long now, long idleNanos) {
        return now - lastRefill > idleNanos;
    }
}