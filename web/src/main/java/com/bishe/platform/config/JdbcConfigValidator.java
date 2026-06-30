package com.bishe.platform.config;

import com.bishe.platform.common.FieldEncryption;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class JdbcConfigValidator {
    private static final Logger log = LoggerFactory.getLogger(JdbcConfigValidator.class);

    private final AppProperties properties;

    public JdbcConfigValidator(AppProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void validate() {
        if (!isJdbcMode(properties.getPersistenceMode())) {
            return;
        }

        boolean hasErrors = false;
        if (isBlank(properties.getDatabaseUrl())) {
            log.error("JDBC 持久化必须设置 BISHE_DB_URL");
            hasErrors = true;
        }
        if (isBlank(properties.getDatabaseUsername())) {
            log.error("JDBC 持久化必须设置 BISHE_DB_USERNAME");
            hasErrors = true;
        }
        if (isUnsafeSecret(properties.getDatabasePassword())) {
            log.error("JDBC 持久化必须设置安全的 BISHE_DB_PASSWORD，不能为空或使用 change-me/demo 默认值");
            hasErrors = true;
        }
        String callbackSecret = properties.getPaymentCallbackSecret();
        if (isUnsafeSecret(callbackSecret) || callbackSecret.length() < 32) {
            log.error("JDBC 持久化必须设置安全的 BISHE_PAYMENT_CALLBACK_SECRET（至少32字符，不能使用demo默认值）");
            hasErrors = true;
        }
        String encryptionKey = properties.getFieldEncryptionKey();
        if (isBlank(encryptionKey) || !FieldEncryption.isValidAes256Key(encryptionKey)) {
            log.error("JDBC 持久化必须设置有效的 BISHE_FIELD_ENCRYPTION_KEY（32字节AES密钥，支持Base64或Hex）");
            hasErrors = true;
        }

        if (hasErrors) {
            throw new IllegalStateException("JDBC 配置验证失败，请设置安全的 BISHE_* 环境变量后再启动");
        }
    }

    private boolean isJdbcMode(String persistenceMode) {
        return "jdbc".equalsIgnoreCase(persistenceMode) || "mysql".equalsIgnoreCase(persistenceMode);
    }

    private boolean isUnsafeSecret(String value) {
        String normalized = value == null ? "" : value.trim().toLowerCase();
        return normalized.isBlank() || "change-me".equals(normalized) || normalized.contains("demo");
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
