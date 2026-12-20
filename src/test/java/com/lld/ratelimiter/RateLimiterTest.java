package com.lld.ratelimiter;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RateLimiterTest {
  @Test void deniesExcessRequestWithRetryAfter() {
    var limiter = new RateLimiter(RateLimiter.Strategy.FIXED_WINDOW, 1, 1000);
    assertTrue(limiter.check("key").allowed());
    var denied = limiter.check("key");
    assertFalse(denied.allowed());
    assertTrue(denied.retryAfterMillis() > 0);
  }
}
