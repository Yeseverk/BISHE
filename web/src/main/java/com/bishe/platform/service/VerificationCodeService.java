package com.bishe.platform.service;

import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Map;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 验证码服务 - 支持Redis/内存双模式
 * Redis启用时使用分布式存储，否则使用本地内存（仅开发环境）
 */
@Service
public class VerificationCodeService {
    private static final Logger log = LoggerFactory.getLogger(VerificationCodeService.class);
    private static final int CODE_LENGTH = 6;
    private static final int CODE_EXPIRY_MINUTES = 5;

    private final Map<String, CodeEntry> codeStore = new ConcurrentHashMap<>();
    private final SecureRandom secureRandom = new SecureRandom();
    private final VerificationCodeSender sender;
    private final RedissonClient redissonClient;

    public VerificationCodeService(VerificationCodeSender sender,
                                   @org.springframework.beans.factory.annotation.Autowired(required = false) RedissonClient redissonClient) {
        this.sender = sender;
        this.redissonClient = redissonClient;
        log.info("验证码服务初始化 - 发送器类型: {}, Redis: {}",
                sender.getType(),
                redissonClient != null ? "启用" : "禁用");
    }

    private static class CodeEntry {
        final String code;
        final LocalDateTime expiry;

        CodeEntry(String code, LocalDateTime expiry) {
            this.code = code;
            this.expiry = expiry;
        }
    }

    /**
     * 发送验证码
     * @param contact 联系方式（手机号/邮箱）
     * @return 是否发送成功
     */
    public boolean sendCode(String contact) {
        String code = generateCode();
        LocalDateTime expiry = LocalDateTime.now().plusMinutes(CODE_EXPIRY_MINUTES);

        // 存储验证码（Redis优先，否则内存）
        if (redissonClient != null) {
            String key = codeKey(contact);
            RBucket<String> bucket = redissonClient.getBucket(key);
            bucket.set(code, Duration.ofMinutes(CODE_EXPIRY_MINUTES));
            log.debug("验证码已存储到Redis: {}", PrivacySanitizer.maskContact(contact));
        } else {
            codeStore.put(contact, new CodeEntry(code, expiry));
            log.warn("验证码使用内存存储（多实例部署不可用）: {}", PrivacySanitizer.maskContact(contact));
        }

        // 调用发送器发送验证码
        boolean sent = sender.send(contact, code);
        if (!sent) {
            removeStoredCode(contact);
            throw new IllegalStateException("验证码发送失败，请稍后重试");
        }
        return true;
    }

    public String debugCode(String contact) {
        if (!"log".equalsIgnoreCase(sender.getType())) {
            return "";
        }
        if (redissonClient != null) {
            String storedCode = redissonClient.<String>getBucket(codeKey(contact)).get();
            return storedCode == null ? "" : storedCode;
        }
        CodeEntry entry = codeStore.get(contact);
        if (entry == null || LocalDateTime.now().isAfter(entry.expiry)) {
            return "";
        }
        return entry.code;
    }

    /**
     * 验证验证码
     * @param contact 联系方式
     * @param code 用户输入的验证码
     * @return 是否验证通过
     */
    public boolean verifyCode(String contact, String code) {
        String storedCode;

        // 从Redis或内存读取验证码
        if (redissonClient != null) {
            String key = codeKey(contact);
            RBucket<String> bucket = redissonClient.getBucket(key);
            storedCode = bucket.get();
            if (storedCode == null) {
                log.warn("验证码不存在（Redis）: {}", PrivacySanitizer.maskContact(contact));
                return false;
            }
            if (!storedCode.equals(code)) {
                log.warn("验证码错误: {}", PrivacySanitizer.maskContact(contact));
                return false;
            }
            // 验证成功后删除（一次性）
            bucket.delete();
        } else {
            CodeEntry entry = codeStore.get(contact);
            if (entry == null) {
                log.warn("验证码不存在（内存）: {}", PrivacySanitizer.maskContact(contact));
                return false;
            }
            if (LocalDateTime.now().isAfter(entry.expiry)) {
                codeStore.remove(contact);
                log.warn("验证码已过期: {}", PrivacySanitizer.maskContact(contact));
                return false;
            }
            if (!entry.code.equals(code)) {
                log.warn("验证码错误: {}", PrivacySanitizer.maskContact(contact));
                return false;
            }
            // 验证成功后删除
            codeStore.remove(contact);
        }

        log.info("验证码验证成功: {}", PrivacySanitizer.maskContact(contact));
        return true;
    }

    private void removeStoredCode(String contact) {
        if (redissonClient != null) {
            redissonClient.getBucket(codeKey(contact)).delete();
        } else {
            codeStore.remove(contact);
        }
    }

    private String codeKey(String contact) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String normalized = contact == null ? "" : contact.trim().toLowerCase(Locale.ROOT);
            return "verification_code:" + HexFormat.of().formatHex(digest.digest(normalized.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("验证码Key计算失败", exception);
        }
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(secureRandom.nextInt(10));
        }
        return code.toString();
    }
}
