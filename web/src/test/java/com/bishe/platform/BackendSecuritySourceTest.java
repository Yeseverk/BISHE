package com.bishe.platform;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

class BackendSecuritySourceTest {
    @Test
    void jdbcStoreReadMethodsMustNotSerializeAllCallersOnTheStoreInstance() throws Exception {
        String source = Files.readString(Path.of("src/main/java/com/bishe/platform/service/JdbcPlatformStore.java"));

        assertFalse(Pattern.compile("public\\s+synchronized\\s+[^\\n]+\\s+read[A-Za-z0-9_]+\\s*\\(")
                .matcher(source)
                .find());
    }

    @Test
    void mysqlProfilesMustNotShipUnsafeSecretDefaults() throws Exception {
        String mysql = Files.readString(Path.of("src/main/resources/application-mysql.yml"));
        String mysqlRedis = Files.readString(Path.of("src/main/resources/application-mysql-with-redis.yml"));

        assertFalse(mysql.contains("change-me"));
        assertFalse(mysqlRedis.contains("${FIELD_ENCRYPTION_KEY"));
        assertFalse(mysqlRedis.contains("PAYMENT_CALLBACK_SECRET:demo"));
        assertFalse(mysqlRedis.contains("${DB_PASSWORD"));
        assertTrue(mysql.contains("BISHE_DB_PASSWORD"));
        assertTrue(mysqlRedis.contains("BISHE_FIELD_ENCRYPTION_KEY"));
        assertTrue(mysqlRedis.contains("BISHE_PAYMENT_CALLBACK_SECRET"));
    }
}
