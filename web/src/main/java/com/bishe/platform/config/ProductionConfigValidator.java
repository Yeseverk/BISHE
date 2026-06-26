package com.bishe.platform.config;

import com.bishe.platform.common.FieldEncryption;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 生产环境配置验证器
 * 在应用启动时检查关键配置项，防止使用不安全的默认值
 */
@Component
@Profile("production")
public class ProductionConfigValidator {
    private static final Logger log = LoggerFactory.getLogger(ProductionConfigValidator.class);
    private final AppProperties properties;

    public ProductionConfigValidator(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void validate() {
        log.info("开始生产环境配置验证...");

        boolean hasErrors = false;

        // 检查持久化模式
        if (!"jdbc".equals(properties.getPersistenceMode())) {
            log.error("生产环境必须使用 jdbc 持久化模式，当前: {}", properties.getPersistenceMode());
            hasErrors = true;
        }

        // 检查管理员token
        String adminToken = properties.getAdminToken();
        if (adminToken == null || adminToken.isBlank()) {
            log.error("生产环境必须设置 BISHE_ADMIN_TOKEN 环境变量");
            hasErrors = true;
        } else if (adminToken.contains("demo") || adminToken.length() < 32) {
            log.error("生产环境管理员token不安全（包含'demo'或长度<32字符）: {}", maskToken(adminToken));
            hasErrors = true;
        }

        // 检查支付回调密钥
        String callbackSecret = properties.getPaymentCallbackSecret();
        if (callbackSecret == null || callbackSecret.isBlank()) {
            log.error("生产环境必须设置 BISHE_PAYMENT_CALLBACK_SECRET 环境变量");
            hasErrors = true;
        } else if (callbackSecret.contains("demo") || callbackSecret.length() < 32) {
            log.error("生产环境支付回调密钥不安全（包含'demo'或长度<32字符）");
            hasErrors = true;
        }

        // 检查字段加密密钥
        String encryptionKey = properties.getFieldEncryptionKey();
        if (encryptionKey == null || encryptionKey.isBlank()) {
            log.error("生产环境必须设置 BISHE_FIELD_ENCRYPTION_KEY 环境变量（用于敏感字段加密）");
            hasErrors = true;
        } else if (!FieldEncryption.isValidAes256Key(encryptionKey)) {
            log.error("生产环境字段加密密钥必须是32字节AES密钥（支持Base64或Hex编码）");
            hasErrors = true;
        }

        // 检查验证码发送器配置
        AppProperties.Sms sms = properties.getSms();
        String smsProvider = sms == null ? "" : nullToEmpty(sms.getProvider()).trim();
        if (smsProvider.isBlank()) {
            log.error("生产环境必须设置 BISHE_SMS_PROVIDER，并提供真实验证码发送器");
            hasErrors = true;
        } else if ("placeholder".equalsIgnoreCase(smsProvider) || "log".equalsIgnoreCase(smsProvider)) {
            log.error("生产环境禁止使用占位或日志验证码发送器，当前: {}", smsProvider);
            hasErrors = true;
        } else if (!"webhook".equalsIgnoreCase(smsProvider)) {
            log.error("当前后端仅内置 webhook 验证码发送器，未支持的 BISHE_SMS_PROVIDER: {}", smsProvider);
            hasErrors = true;
        } else {
            String webhookUrl = nullToEmpty(sms.getWebhookUrl()).trim();
            String webhookSecret = nullToEmpty(sms.getWebhookSecret()).trim();
            if (!webhookUrl.startsWith("https://")) {
                log.error("生产环境 BISHE_SMS_WEBHOOK_URL 必须使用 https:// 地址");
                hasErrors = true;
            }
            if (webhookSecret.length() < 32) {
                log.error("生产环境 BISHE_SMS_WEBHOOK_SECRET 长度不足（至少32字符）");
                hasErrors = true;
            }
        }

        // 检查CORS白名单
        String corsAllowedOrigins = nullToEmpty(properties.getCorsAllowedOrigins()).trim();
        if (corsAllowedOrigins.isBlank()) {
            log.error("生产环境必须设置 BISHE_CORS_ALLOWED_ORIGINS");
            hasErrors = true;
        } else {
            for (String origin : corsAllowedOrigins.split(",")) {
                String normalizedOrigin = origin.trim();
                if (normalizedOrigin.isBlank()) {
                    log.error("生产环境 CORS 白名单包含空域名，请检查 BISHE_CORS_ALLOWED_ORIGINS");
                    hasErrors = true;
                    continue;
                }
                if ("*".equals(normalizedOrigin)) {
                    log.error("生产环境禁止使用通配 CORS 白名单");
                    hasErrors = true;
                }
                if (!normalizedOrigin.startsWith("https://")) {
                    log.error("生产环境 CORS 白名单必须使用 https:// 域名，当前: {}", normalizedOrigin);
                    hasErrors = true;
                }
                if (isLocalOrigin(normalizedOrigin)) {
                    log.error("生产环境 CORS 白名单不能使用本地开发地址，当前: {}", normalizedOrigin);
                    hasErrors = true;
                }
            }
        }

        // 检查Redis配置（如果启用）
        if (properties.getRedis().isEnabled()) {
            String redisUrl = properties.getRedis().getUrl();
            if (redisUrl == null || redisUrl.isBlank()) {
                log.error("生产环境启用Redis但未设置 BISHE_REDIS_URL 环境变量");
                hasErrors = true;
            } else if (!redisUrl.startsWith("redis://") && !redisUrl.startsWith("rediss://")) {
                log.error("生产环境Redis URL格式无效（必须以redis://或rediss://开头）: {}", redisUrl);
                hasErrors = true;
            }
        }

        // 检查限流配置：生产环境启用限流必须使用Redis
        if (properties.isRateLimitEnabled() && !properties.getRedis().isEnabled()) {
            log.error("生产环境启用限流但未启用Redis，多实例部署限流将失效");
            log.error("请设置 app.redis.enabled=true 或 app.rate-limit-enabled=false");
            hasErrors = true;
        }

        if (hasErrors) {
            log.error("生产环境配置验证失败，请检查以上错误并设置正确的环境变量");
            log.error("参考配置示例: src/main/resources/application-production.yml");
            throw new IllegalStateException("生产环境配置验证失败，应用启动中止");
        }

        log.info("生产环境配置验证通过 ✓");
    }

    private String maskToken(String token) {
        if (token == null || token.length() <= 8) {
            return "***";
        }
        return token.substring(0, 4) + "***" + token.substring(token.length() - 4);
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private boolean isLocalOrigin(String origin) {
        String lower = origin.toLowerCase();
        return lower.contains("://localhost")
                || lower.contains("://127.0.0.1")
                || lower.contains("://[::1]");
    }
}
