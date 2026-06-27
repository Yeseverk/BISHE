package com.bishe.platform;

import com.bishe.platform.common.RequestContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RequestContextTest {
    @AfterEach
    void tearDown() {
        RequestContext.clear();
    }

    @Test
    void bindKeepsSafeClientRequestId() {
        String requestId = RequestContext.bind("req_20260614.A-1");

        assertEquals("req_20260614.A-1", requestId);
        assertEquals(requestId, RequestContext.currentRequestId());
    }

    @Test
    void bindGeneratesPublicRequestIdFormatWhenMissing() {
        String requestId = RequestContext.bind("");

        assertTrue(requestId.matches("REQ-[A-Z0-9]{12}"));
        assertEquals(requestId, RequestContext.currentRequestId());
    }

    @Test
    void bindReplacesUnsafeClientRequestId() {
        String requestId = RequestContext.bind("bad\"}\r\nX-Evil: true");

        assertNotEquals("bad\"}\r\nX-Evil: true", requestId);
        assertTrue(requestId.matches("[A-Za-z0-9._-]{1,64}"));
    }

    @Test
    void bindReplacesOverlongClientRequestId() {
        String requestId = RequestContext.bind("a".repeat(65));

        assertNotEquals("a".repeat(65), requestId);
        assertTrue(requestId.matches("[A-Za-z0-9._-]{1,64}"));
    }
}
