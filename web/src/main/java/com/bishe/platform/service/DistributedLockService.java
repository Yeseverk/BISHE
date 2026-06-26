package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/**
 * 分布式锁服务
 *
 * 当Redis可用时使用Redisson分布式锁，否则降级到synchronized本地锁
 */
@Service
public class DistributedLockService {

    private static final Logger log = LoggerFactory.getLogger(DistributedLockService.class);
    private static final int DEFAULT_WAIT_TIME = 10;
    private static final int DEFAULT_LEASE_TIME = 30;

    private final RedissonClient redissonClient;
    private final boolean redisEnabled;

    public DistributedLockService(@Autowired(required = false) RedissonClient redissonClient,
                                   AppProperties properties) {
        this.redissonClient = redissonClient;
        this.redisEnabled = properties.getRedis().isEnabled() && redissonClient != null;

        if (redisEnabled) {
            log.info("分布式锁服务已启用（Redisson）");
        } else {
            log.warn("分布式锁服务降级到本地synchronized锁（Redis未配置）");
        }
    }

    /**
     * 执行带锁的操作
     *
     * @param lockKey 锁key
     * @param action 要执行的操作
     * @return 操作结果
     */
    public <T> T withLock(String lockKey, Supplier<T> action) {
        return withLock(lockKey, DEFAULT_WAIT_TIME, DEFAULT_LEASE_TIME, action);
    }

    /**
     * 执行带锁的操作（自定义超时）
     *
     * @param lockKey 锁key
     * @param waitTime 等待获取锁的时间（秒）
     * @param leaseTime 锁自动释放时间（秒）
     * @param action 要执行的操作
     * @return 操作结果
     */
    public <T> T withLock(String lockKey, int waitTime, int leaseTime, Supplier<T> action) {
        if (redisEnabled) {
            return withRedisLock(lockKey, waitTime, leaseTime, action);
        } else {
            return withLocalLock(lockKey, action);
        }
    }

    /**
     * 使用Redisson分布式锁
     */
    private <T> T withRedisLock(String lockKey, int waitTime, int leaseTime, Supplier<T> action) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            boolean acquired = lock.tryLock(waitTime, leaseTime, TimeUnit.SECONDS);
            if (!acquired) {
                throw new IllegalStateException("获取分布式锁超时: " + lockKey);
            }
            return action.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("获取分布式锁被中断: " + lockKey, e);
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /**
     * 使用本地synchronized锁（降级方案）
     */
    private <T> T withLocalLock(String lockKey, Supplier<T> action) {
        // 使用String.intern()确保相同lockKey使用同一个对象
        synchronized (lockKey.intern()) {
            return action.get();
        }
    }

    /**
     * 检查Redis是否可用
     */
    public boolean isRedisEnabled() {
        return redisEnabled;
    }
}
