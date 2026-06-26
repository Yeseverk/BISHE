package com.bishe.platform.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Redis配置（可选）
 * 只在app.redis.enabled=true时启用
 */
@Configuration
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisConfig {

    private final AppProperties properties;

    public RedisConfig(AppProperties properties) {
        this.properties = properties;
    }

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();

        // 单机模式
        String redisUrl = properties.getRedis().getUrl();
        if (redisUrl == null || redisUrl.isEmpty()) {
            redisUrl = "redis://127.0.0.1:6379";
        }

        config.useSingleServer()
            .setAddress(redisUrl)
            .setConnectionPoolSize(64)
            .setConnectionMinimumIdleSize(10)
            .setIdleConnectionTimeout(10000)
            .setConnectTimeout(10000)
            .setTimeout(3000)
            .setRetryAttempts(3)
            .setRetryInterval(1500);

        String password = properties.getRedis().getPassword();
        if (password != null && !password.isEmpty()) {
            config.useSingleServer().setPassword(password);
        }

        return Redisson.create(config);
    }
}
