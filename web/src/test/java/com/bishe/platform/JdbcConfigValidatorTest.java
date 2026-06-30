package com.bishe.platform;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.config.JdbcConfigValidator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JdbcConfigValidatorTest {
    private static final String AES_256_HEX_KEY = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

    @Test
    void shouldRejectJdbcModeWithoutSecureSecrets() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setDatabaseUrl("jdbc:mysql://127.0.0.1:3306/bishe_platform");
        props.setDatabaseUsername("bishe_app");
        props.setDatabasePassword("");
        props.setPaymentCallbackSecret("demo-callback-sign");
        props.setFieldEncryptionKey("");

        JdbcConfigValidator validator = new JdbcConfigValidator(props);

        IllegalStateException exception = assertThrows(IllegalStateException.class, validator::validate);
        assertTrue(exception.getMessage().contains("JDBC"));
    }

    @Test
    void shouldIgnoreJsonModeForLocalSingleMachine() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("json");

        JdbcConfigValidator validator = new JdbcConfigValidator(props);

        assertDoesNotThrow(validator::validate);
    }

    @Test
    void shouldAcceptSecureJdbcMode() {
        AppProperties props = new AppProperties();
        props.setPersistenceMode("jdbc");
        props.setDatabaseUrl("jdbc:mysql://127.0.0.1:3306/bishe_platform");
        props.setDatabaseUsername("bishe_app");
        props.setDatabasePassword("local-dev-password");
        props.setPaymentCallbackSecret("local-payment-secret-32chars-ok-value");
        props.setFieldEncryptionKey(AES_256_HEX_KEY);

        JdbcConfigValidator validator = new JdbcConfigValidator(props);

        assertDoesNotThrow(validator::validate);
    }
}
