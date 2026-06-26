package com.bishe.platform;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.config.ProductionConfigValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 生产配置校验器测试
 * 验证生产环境配置缺失时能正确fail-fast
 */
class ProductionConfigValidatorTest {
    private static final String AES_256_HEX_KEY = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    void shouldRejectEmptyAdminToken() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectShortAdminToken() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("short");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectDemoToken() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("demo-admin-token-should-not-be-used");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectEmptyPaymentSecret() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectEmptyEncryptionKey() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey("");

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectWrongPersistenceMode() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("json");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectRedisEnabledWithoutUrl() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(true);
        redis.setUrl("");
        props.setRedis(redis);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldRejectInvalidRedisUrl() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(true);
        redis.setUrl("http://invalid-scheme:6379");
        props.setRedis(redis);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldAcceptValidProductionConfig() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long-ok");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);
        props.setCorsAllowedOrigins("https://www.example.com,https://admin.example.com");

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(true);
        redis.setUrl("redis://localhost:6379");
        redis.setPassword("test-password");
        props.setRedis(redis);
        props.setSms(validSms());

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        assertDoesNotThrow(validator::validate);
    }

    @Test
    void shouldRejectMissingSmsProvider() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long-ok");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(true);
        redis.setUrl("redis://localhost:6379");
        props.setRedis(redis);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    @Test
    void shouldAcceptRedisDisabled() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long-ok");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);
        props.setRateLimitEnabled(false); // 关闭限流，允许Redis禁用
        props.setCorsAllowedOrigins("https://www.example.com");

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(false);
        props.setRedis(redis);
        props.setSms(validSms());

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        assertDoesNotThrow(validator::validate);
    }

    @Test
    void shouldRejectWildcardCorsOrigin() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setAdminToken("test-admin-token-32chars-long-secure");
        props.setPaymentCallbackSecret("test-payment-secret-32chars-long-ok");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);
        props.setCorsAllowedOrigins("*");
        props.setRateLimitEnabled(false);
        props.setSms(validSms());

        AppProperties.Redis redis = new AppProperties.Redis();
        redis.setEnabled(false);
        props.setRedis(redis);

        ProductionConfigValidator validator = new ProductionConfigValidator(props);

        IllegalStateException ex = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(ex.getMessage().contains("配置验证失败"));
    }

    private AppProperties.Sms validSms() {
        AppProperties.Sms sms = new AppProperties.Sms();
        sms.setProvider("webhook");
        sms.setWebhookUrl("https://sms-gateway.example.com/send");
        sms.setWebhookSecret("test-sms-webhook-secret-32chars-ok");
        return sms;
    }
}
