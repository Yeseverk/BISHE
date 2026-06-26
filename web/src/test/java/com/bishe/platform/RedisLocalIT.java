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

import java.util.List;
import java.util.UUID;
import java.util.stream.StreamSupport;

import static org.junit.jupiter.api.Assertions.*;

class RedisLocalIT {
    private static final String REDIS_URL = System.getProperty("local.redis.url", "redis://127.0.0.1:6379");
    private static final String REDIS_PASSWORD = System.getProperty("local.redis.password", "");

    private RedissonClient redissonClient;

    @BeforeEach
    void setUp() {
        Config config = new Config();
        var server = config.useSingleServer().setAddress(REDIS_URL);
        if (!REDIS_PASSWORD.isBlank()) {
            server.setPassword(REDIS_PASSWORD);
        }
        redissonClient = Redisson.create(config);
        redissonClient.getKeys().deleteByPattern("local_it:*");
        redissonClient.getKeys().deleteByPattern("rate_limit:local_it:*");
        redissonClient.getKeys().deleteByPattern("verification_code:*");
    }

    @AfterEach
    void tearDown() {
        if (redissonClient != null) {
            redissonClient.getKeys().deleteByPattern("local_it:*");
            redissonClient.getKeys().deleteByPattern("rate_limit:local_it:*");
            redissonClient.getKeys().deleteByPattern("verification_code:*");
            redissonClient.shutdown();
        }
    }

    @Test
    void rateLimitUsesLocalRedisDistributedLimiter() {
        AppProperties properties = new AppProperties();
        properties.setRateLimitEnabled(true);

        RateLimitService service = new RateLimitService(properties, redissonClient);
        String key = "local_it:" + UUID.randomUUID();

        assertTrue(service.tryAcquire(key, 2, 60));
        assertTrue(service.tryAcquire(key, 2, 60));
        assertFalse(service.tryAcquire(key, 2, 60));
    }

    @Test
    void verificationCodeUsesLocalRedisHashedKeyAndDeletesAfterSuccess() {
        CapturingSender sender = new CapturingSender();
        VerificationCodeService service = new VerificationCodeService(sender, redissonClient);
        String contact = "local-it-" + UUID.randomUUID() + "@example.com";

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

    private static class CapturingSender implements VerificationCodeSender {
        private String lastCode;

        @Override
        public boolean send(String contact, String code) {
            this.lastCode = code;
            return true;
        }

        @Override
        public String getType() {
            return "capturing-local";
        }
    }
}
