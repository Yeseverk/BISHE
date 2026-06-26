package com.bishe.platform;

import com.bishe.platform.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Redis配置绑定测试 - 验证P0-3修复
 * 确保application-production.yml的Redis配置能正确绑定到AppProperties
 */
@SpringBootTest
@ActiveProfiles("test")
class RedisConfigBindingTest {

    @Autowired
    private AppProperties properties;

    @Test
    void testRedisConfigBinding() {
        // 测试配置中redis.enabled=false能正确绑定
        assertNotNull(properties.getRedis(), "Redis配置对象应存在");
        assertFalse(properties.getRedis().isEnabled(), "测试环境Redis应禁用");

        // 验证默认URL能被读取
        String url = properties.getRedis().getUrl();
        assertNotNull(url, "Redis URL不应为null");
        assertTrue(url.startsWith("redis://"), "Redis URL应以redis://开头");
    }

    @Test
    void testRedisPasswordBinding() {
        // 测试环境密码为空
        String password = properties.getRedis().getPassword();
        assertNotNull(password, "Redis密码字段不应为null（可为空字符串）");
    }

    @Test
    void testRedisUrlFormat() {
        // 验证URL格式校验逻辑
        String url = properties.getRedis().getUrl();
        // 合法格式: redis://host:port 或 rediss://host:port
        boolean validFormat = url.startsWith("redis://") || url.startsWith("rediss://");
        assertTrue(validFormat, "Redis URL必须以redis://或rediss://开头");
    }
}
