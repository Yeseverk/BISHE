package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateIntervalUnit;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class RateLimitService {
    private static final Logger log = LoggerFactory.getLogger(RateLimitService.class);
    private final AppProperties properties;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final AtomicInteger cleanupCursor = new AtomicInteger();
    private final RedissonClient redissonClient;

    public RateLimitService(AppProperties properties,
                           @org.springframework.beans.factory.annotation.Autowired(required = false) RedissonClient redissonClient) {
        this.properties = properties;
        this.redissonClient = redissonClient;
        if (redissonClient != null) {
            log.info("限流服务使用Redis（分布式模式）");
        } else {
            log.warn("限流服务降级到内存模式（多实例部署不可用）");
        }
    }

    public Decision check(HttpServletRequest request) {
        if (!properties.isRateLimitEnabled()) {
            return Decision.unlimited();
        }

        String path = request.getRequestURI();
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        if (!path.startsWith("/api/") || "OPTIONS".equals(method) || "/api/public/health".equals(path)) {
            return Decision.unlimited();
        }

        int limit = resolveLimit(path, method);
        int windowSeconds = Math.max(1, properties.getRateLimitWindowSeconds());
        if (limit <= 0) {
            return Decision.unlimited();
        }

        long now = System.currentTimeMillis();
        long windowMillis = windowSeconds * 1000L;
        String key = clientKey(request) + "|" + method + "|" + path;
        if (redissonClient != null) {
            return checkDistributed(key, limit, windowSeconds);
        }

        Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(now + windowMillis));
        Decision decision;
        synchronized (bucket) {
            if (now >= bucket.resetAtMillis) {
                bucket.count = 0;
                bucket.resetAtMillis = now + windowMillis;
            }
            int retryAfterSeconds = (int) Math.max(1, Math.ceil((bucket.resetAtMillis - now) / 1000.0));
            if (bucket.count >= limit) {
                decision = new Decision(true, false, limit, 0, retryAfterSeconds);
            } else {
                bucket.count += 1;
                decision = new Decision(true, true, limit, Math.max(0, limit - bucket.count), retryAfterSeconds);
            }
        }
        cleanupExpired(now);
        return decision;
    }

    private Decision checkDistributed(String key, int limit, int windowSeconds) {
        String redisKey = "rate_limit:http:" + key;
        RRateLimiter limiter = redissonClient.getRateLimiter(redisKey);
        if (!limiter.isExists()) {
            limiter.trySetRate(RateType.OVERALL, limit, windowSeconds, RateIntervalUnit.SECONDS);
        }
        boolean allowed = limiter.tryAcquire();
        int remaining = (int) Math.max(0, Math.min(Integer.MAX_VALUE, limiter.availablePermits()));
        return new Decision(true, allowed, limit, allowed ? remaining : 0, windowSeconds);
    }

    /**
     * 通用速率限制检查（支持自定义key、limit、窗口）
     * Redis可用时使用分布式限流，否则使用本地内存
     *
     * @param key 限流键
     * @param limit 窗口内最大请求数
     * @param windowSeconds 窗口秒数
     * @return 是否允许通过
     */
    public boolean tryAcquire(String key, int limit, int windowSeconds) {
        if (redissonClient != null) {
            // 分布式限流
            String redisKey = "rate_limit:" + key;
            RRateLimiter limiter = redissonClient.getRateLimiter(redisKey);
            if (!limiter.isExists()) {
                limiter.trySetRate(RateType.OVERALL, limit, windowSeconds, RateIntervalUnit.SECONDS);
            }
            return limiter.tryAcquire();
        } else {
            // 本地内存限流（仅单实例有效）
            long now = System.currentTimeMillis();
            long windowMillis = windowSeconds * 1000L;
            Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(now + windowMillis));
            synchronized (bucket) {
                if (now >= bucket.resetAtMillis) {
                    bucket.count = 0;
                    bucket.resetAtMillis = now + windowMillis;
                }
                if (bucket.count >= limit) {
                    return false;
                }
                bucket.count += 1;
                return true;
            }
        }
    }

    private int resolveLimit(String path, String method) {
        if ("GET".equals(method) || "HEAD".equals(method)) {
            return properties.getReadRateLimit();
        }
        if (path.startsWith("/api/admin/")) {
            return properties.getAdminWriteRateLimit();
        }
        if (path.startsWith("/api/public/")) {
            return properties.getPublicWriteRateLimit();
        }
        return properties.getReadRateLimit();
    }

    private String clientKey(HttpServletRequest request) {
        if (properties.isTrustProxyHeaders()) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                return cleanClientIp(forwardedFor.split(",")[0]);
            }
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return cleanClientIp(realIp);
            }
        }
        return cleanClientIp(request.getRemoteAddr());
    }

    private String cleanClientIp(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String cleaned = value.trim();
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }

    private void cleanupExpired(long now) {
        if (cleanupCursor.incrementAndGet() % 1000 != 0) {
            return;
        }
        buckets.entrySet().removeIf(entry -> entry.getValue().resetAtMillis < now);
    }

    public record Decision(boolean limited, boolean allowed, int limit, int remaining, int retryAfterSeconds) {
        public static Decision unlimited() {
            return new Decision(false, true, 0, 0, 0);
        }
    }

    private static class Bucket {
        private int count;
        private long resetAtMillis;

        private Bucket(long resetAtMillis) {
            this.resetAtMillis = resetAtMillis;
        }
    }
}
