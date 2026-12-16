package com.expensetracker;

import com.expensetracker.ratelimit.RateLimitResult;
import com.expensetracker.ratelimit.RateLimiterService;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static com.expensetracker.ratelimit.RateLimiterService.Policy.API;
import static com.expensetracker.ratelimit.RateLimiterService.Policy.AUTH;
import static org.junit.jupiter.api.Assertions.*;

class RateLimiterServiceTest {

    private static final long SECOND = 1_000_000_000L;

    private final AtomicLong now = new AtomicLong(1_000 * SECOND);

    /**
     * auth: 3 sorğu / 60 san (20 san-də bir token), api: 100 / 60 san
     */
    private RateLimiterService service() {
        return new RateLimiterService(true, 3, 60, 100, 60, now::get);
    }

    private void exhaust(RateLimiterService service, RateLimiterService.Policy policy, String key) {
        for (int i = 0; i < 3; i++) {
            assertTrue(service.tryConsume(policy, key).allowed());
        }
    }

    @Test
    void allowsRequestsUpToCapacity_thenRejects() {
        RateLimiterService service = service();

        exhaust(service, AUTH, "ip:1");
        RateLimitResult rejected = service.tryConsume(AUTH, "ip:1");

        assertFalse(rejected.allowed());
        assertEquals(0, rejected.remaining());
        assertEquals(20, rejected.retryAfterSeconds());
    }

    @Test
    void remainingCountsDown() {
        RateLimiterService service = service();

        assertEquals(2, service.tryConsume(AUTH, "ip:1").remaining());
        assertEquals(1, service.tryConsume(AUTH, "ip:1").remaining());
        assertEquals(0, service.tryConsume(AUTH, "ip:1").remaining());
    }

    @Test
    void tokensRefillOverTime() {
        RateLimiterService service = service();
        exhaust(service, AUTH, "ip:1");
        assertFalse(service.tryConsume(AUTH, "ip:1").allowed());

        now.addAndGet(20 * SECOND);   // bir token qayıtdı

        assertTrue(service.tryConsume(AUTH, "ip:1").allowed());
        assertFalse(service.tryConsume(AUTH, "ip:1").allowed());
    }

    @Test
    void longIdlePeriod_neverGivesMoreThanCapacity() {
        RateLimiterService service = service();
        exhaust(service, AUTH, "ip:1");

        now.addAndGet(600 * SECOND);

        exhaust(service, AUTH, "ip:1");
        assertFalse(service.tryConsume(AUTH, "ip:1").allowed());
    }

    @Test
    void differentKeysHaveIndependentLimits() {
        RateLimiterService service = service();
        exhaust(service, AUTH, "ip:1");

        assertTrue(service.tryConsume(AUTH, "ip:2").allowed());
    }

    @Test
    void differentPoliciesHaveIndependentLimits() {
        RateLimiterService service = service();
        exhaust(service, AUTH, "ip:1");

        assertTrue(service.tryConsume(API, "ip:1").allowed());
    }

    @Test
    void whenDisabled_everythingIsAllowed() {
        RateLimiterService service = new RateLimiterService(false, 3, 60, 100, 60, now::get);

        for (int i = 0; i < 50; i++) {
            assertTrue(service.tryConsume(AUTH, "ip:1").allowed());
        }
    }
}