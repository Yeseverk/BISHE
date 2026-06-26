package com.bishe.platform;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RedissonClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.*;

class RateLimitServiceTest {

    @Test
    void checkUsesRedisRateLimiterWhenRedissonIsAvailable() {
        AppProperties properties = new AppProperties();
        properties.setRateLimitEnabled(true);
        properties.setRateLimitWindowSeconds(60);
        properties.setPublicWriteRateLimit(5);

        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        when(redissonClient.getRateLimiter(startsWith("rate_limit:http:"))).thenReturn(limiter);
        when(limiter.isExists()).thenReturn(true);
        when(limiter.tryAcquire()).thenReturn(true);
        when(limiter.availablePermits()).thenReturn(4L);

        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/public/leads");
        when(request.getMethod()).thenReturn("POST");
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        RateLimitService service = new RateLimitService(properties, redissonClient);
        RateLimitService.Decision decision = service.check(request);

        assertTrue(decision.allowed());
        assertEquals(5, decision.limit());
        assertEquals(4, decision.remaining());
        verify(redissonClient).getRateLimiter(startsWith("rate_limit:http:"));
        verify(limiter).tryAcquire();
    }

    @Test
    void checkIgnoresForwardedForByDefault() {
        AppProperties properties = new AppProperties();
        properties.setRateLimitEnabled(true);
        properties.setRateLimitWindowSeconds(60);
        properties.setPublicWriteRateLimit(1);

        RateLimitService service = new RateLimitService(properties, null);

        assertTrue(service.check(request("8.8.8.8", "1.1.1.1")).allowed());
        assertFalse(service.check(request("8.8.8.8", "2.2.2.2")).allowed());
    }

    @Test
    void checkUsesForwardedForOnlyWhenTrustedProxyHeadersAreEnabled() {
        AppProperties properties = new AppProperties();
        properties.setRateLimitEnabled(true);
        properties.setRateLimitWindowSeconds(60);
        properties.setPublicWriteRateLimit(1);
        properties.setTrustProxyHeaders(true);

        RateLimitService service = new RateLimitService(properties, null);

        assertTrue(service.check(request("8.8.8.8", "1.1.1.1")).allowed());
        assertTrue(service.check(request("8.8.8.8", "2.2.2.2")).allowed());
    }

    private HttpServletRequest request(String remoteAddr, String forwardedFor) {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/api/public/leads");
        when(request.getMethod()).thenReturn("POST");
        when(request.getRemoteAddr()).thenReturn(remoteAddr);
        when(request.getHeader("X-Forwarded-For")).thenReturn(forwardedFor);
        return request;
    }
}
