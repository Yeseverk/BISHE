package com.bishe.platform;

import com.bishe.platform.service.RateLimitDecisionService;
import com.bishe.platform.service.RateLimitService;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RateLimitDecisionServiceTest {

    @Test
    void contactRateLimitKeysDoNotContainRawContact() {
        RateLimitService rateLimitService = mock(RateLimitService.class);
        when(rateLimitService.tryAcquire(anyString(), anyInt(), anyInt())).thenReturn(true);

        RateLimitDecisionService service = new RateLimitDecisionService(rateLimitService);
        service.checkSendCodeRateLimit("13800138000", "127.0.0.1");
        service.checkLoginRateLimit("13800138000", "127.0.0.1");

        verify(rateLimitService, never()).tryAcquire(contains("13800138000"), anyInt(), anyInt());
        verify(rateLimitService, times(4)).tryAcquire(anyString(), anyInt(), anyInt());
    }
}
