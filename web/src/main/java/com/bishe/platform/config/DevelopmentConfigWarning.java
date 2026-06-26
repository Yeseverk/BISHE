package com.bishe.platform.config;

import com.bishe.platform.config.AppProperties;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 开发环境密钥检查器
 * 即使在非生产环境，也应该使用真实密钥而非空值
 */
@Component
@Profile("!production")
public class DevelopmentConfigWarning {
    private static final Logger log = LoggerFactory.getLogger(DevelopmentConfigWarning.class);
    private final AppProperties properties;

    public DevelopmentConfigWarning(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void checkConfig() {
        boolean hasWarnings = false;

        String adminToken = properties.getAdminToken();
        if (adminToken == null || adminToken.isBlank()) {
            log.warn("⚠️  BISHE_ADMIN_TOKEN 未配置，应用将无法创建管理员账户");
            hasWarnings = true;
        } else if (adminToken.length() < 16) {
            log.warn("⚠️  BISHE_ADMIN_TOKEN 长度过短（<16），建议使用32字符以上的随机字符串");
            hasWarnings = true;
        }

        String callbackSecret = properties.getPaymentCallbackSecret();
        if (callbackSecret == null || callbackSecret.isBlank()) {
            log.warn("⚠️  BISHE_PAYMENT_CALLBACK_SECRET 未配置，支付回调功能将无法使用");
            hasWarnings = true;
        } else if (callbackSecret.length() < 16) {
            log.warn("⚠️  BISHE_PAYMENT_CALLBACK_SECRET 长度过短（<16），存在安全风险");
            hasWarnings = true;
        }

        String encryptionKey = properties.getFieldEncryptionKey();
        if (encryptionKey == null || encryptionKey.isBlank()) {
            log.warn("⚠️  BISHE_FIELD_ENCRYPTION_KEY 未配置，敏感字段将明文存储");
            hasWarnings = true;
        }

        if (hasWarnings) {
            log.warn("=====================================================");
            log.warn("开发环境配置警告：部分密钥未配置或不安全");
            log.warn("虽然非生产环境可以运行，但建议配置真实密钥进行完整测试");
            log.warn("生成密钥示例: openssl rand -hex 32");
            log.warn("=====================================================");
        } else {
            log.info("开发环境配置检查通过 ✓");
        }
    }
}
