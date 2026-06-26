package com.bishe.platform.config;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.common.RequestContext;
import com.bishe.platform.service.RateLimitService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class RequestIdFilter extends OncePerRequestFilter {
    private static final String HEADER = "X-Request-Id";
    private final AppProperties properties;
    private final RateLimitService rateLimitService;

    public RequestIdFilter(AppProperties properties, RateLimitService rateLimitService) {
        this.properties = properties;
        this.rateLimitService = rateLimitService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String requestId = RequestContext.bind(request.getHeader(HEADER));
        response.setHeader(HEADER, requestId);
        applySecurityHeaders(response);
        if (isRequestTooLarge(request)) {
            rejectTooLarge(response, requestId);
            AuditContext.clear();
            RequestContext.clear();
            return;
        }
        RateLimitService.Decision decision = rateLimitService.check(request);
        applyRateLimitHeaders(response, decision);
        if (!decision.allowed()) {
            rejectRateLimited(response, requestId, decision);
            AuditContext.clear();
            RequestContext.clear();
            return;
        }
        try {
            filterChain.doFilter(request, response);
        } finally {
            AuditContext.clear();
            RequestContext.clear();
        }
    }

    private void applySecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.setHeader("Permissions-Policy", "camera=(), microphone=(), geolocation=()");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
    }

    private boolean isRequestTooLarge(HttpServletRequest request) {
        long maxRequestBytes = properties.getMaxRequestBytes();
        return maxRequestBytes > 0 && request.getContentLengthLong() > maxRequestBytes;
    }

    private void rejectTooLarge(HttpServletResponse response, String requestId) throws IOException {
        response.setStatus(413);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"ok\":false,\"message\":\"请求体过大，请精简内容后重试\",\"data\":null,\"requestId\":\"" + requestId + "\"}");
    }

    private void applyRateLimitHeaders(HttpServletResponse response, RateLimitService.Decision decision) {
        if (!decision.limited()) {
            return;
        }
        response.setHeader("X-RateLimit-Limit", String.valueOf(decision.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(decision.remaining()));
        response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
    }

    private void rejectRateLimited(HttpServletResponse response, String requestId, RateLimitService.Decision decision) throws IOException {
        response.setStatus(429);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"ok\":false,\"message\":\"请求过于频繁，请稍后再试\",\"data\":{\"retryAfterSeconds\":" + decision.retryAfterSeconds() + "},\"requestId\":\"" + requestId + "\"}");
    }
}
