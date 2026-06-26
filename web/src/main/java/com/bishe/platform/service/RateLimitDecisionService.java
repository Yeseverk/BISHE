package com.bishe.platform.service;

import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

/**
 * 速率限制决策
 */
@Service
public class RateLimitDecisionService {

    private final RateLimitService rateLimitService;

    public RateLimitDecisionService(RateLimitService rateLimitService) {
        this.rateLimitService = rateLimitService;
    }

    /**
     * 检查验证码发送速率限制
     * 限制规则：每个联系方式1分钟1次，每个IP 1分钟5次
     */
    public void checkSendCodeRateLimit(String contact, String clientIp) {
        String contactHash = hashContact(contact);
        // 按联系方式限流：1分钟1次
        if (!rateLimitService.tryAcquire("send_code:contact:" + contactHash, 1, 60)) {
            throw new com.bishe.platform.common.BadRequestException(
                    "操作过于频繁，请稍后再试（每分钟最多发送1次验证码）");
        }

        // 按IP限流：1分钟5次
        if (!rateLimitService.tryAcquire("send_code:ip:" + clientIp, 5, 60)) {
            throw new com.bishe.platform.common.BadRequestException(
                    "操作过于频繁，请稍后再试（IP限流）");
        }
    }

    /**
     * 检查登录速率限制
     * 限制规则：每个联系方式1分钟3次，每个IP 1分钟10次
     */
    public void checkLoginRateLimit(String contact, String clientIp) {
        String contactHash = hashContact(contact);
        // 按联系方式限流：1分钟3次
        if (!rateLimitService.tryAcquire("login:contact:" + contactHash, 3, 60)) {
            throw new com.bishe.platform.common.BadRequestException(
                    "登录尝试过于频繁，请稍后再试");
        }

        // 按IP限流：1分钟10次
        if (!rateLimitService.tryAcquire("login:ip:" + clientIp, 10, 60)) {
            throw new com.bishe.platform.common.BadRequestException(
                    "登录尝试过于频繁，请稍后再试（IP限流）");
        }
    }

    private String hashContact(String contact) {
        try {
            String normalized = contact == null ? "" : contact.trim().toLowerCase(Locale.ROOT);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("限流Key计算失败", exception);
        }
    }
}
