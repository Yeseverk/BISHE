package com.bishe.platform;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.service.RateLimitService;
import com.bishe.platform.service.VerificationCodeSender;
import com.bishe.platform.service.VerificationCodeService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class RedisIntegrationIT {
    @Container
    private static final GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    private RedissonClient redissonClient;

    @BeforeEach
    void setUp() {
        Config config = new Config();
        config.useSingleServer().setAddress(redisAddress());
        redissonClient = Redisson.create(config);
        redissonClient.getKeys().flushdb();
    }

    @AfterEach
    void tearDown() {
        if (redissonClient != null) {
            redissonClient.shutdown();
        }
    }

    @Test
    void rateLimitUsesRedisDistributedLimiter() {
        AppProperties properties = new AppProperties();
        properties.setRateLimitEnabled(true);

        RateLimitService service = new RateLimitService(properties, redissonClient);
        String key = "it:" + UUID.randomUUID();

        assertTrue(service.tryAcquire(key, 2, 60));
        assertTrue(service.tryAcquire(key, 2, 60));
        assertFalse(service.tryAcquire(key, 2, 60));
    }

    @Test
    void verificationCodeUsesRedisHashedKeyAndDeletesAfterSuccess() {
        CapturingSender sender = new CapturingSender();
        VerificationCodeService service = new VerificationCodeService(sender, redissonClient);
        String contact = "redis-it-" + UUID.randomUUID() + "@example.com";

        assertTrue(service.sendCode(contact));
        assertNotNull(sender.lastCode);
        assertEquals(0L, redissonClient.getKeys().countExists("verification_code:" + contact));

        List<String> keys = StreamSupport.stream(
                redissonClient.getKeys().getKeysByPattern("verification_code:*").spliterator(), false
        ).toList();
        assertEquals(1, keys.size());
        assertFalse(keys.get(0).contains(contact));

        assertTrue(service.verifyCode(contact, sender.lastCode));
        assertFalse(service.verifyCode(contact, sender.lastCode));
        assertEquals(0L, redissonClient.getKeys().countExists(keys.get(0)));
    }

    private String redisAddress() {
        return "redis://" + redis.getHost() + ":" + redis.getMappedPort(6379);
    }

    private static class CapturingSender implements VerificationCodeSender {
        private String lastCode;

        @Override
        public boolean send(String contact, String code) {
            this.lastCode = code;
            return true;
        }

        @Override
        public String getType() {
            return "capturing";
        }
    }
}
