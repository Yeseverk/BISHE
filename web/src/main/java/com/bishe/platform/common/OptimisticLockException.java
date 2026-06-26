package com.bishe.platform.common;

/**
 * 乐观锁冲突异常
 * 当检测到并发修改冲突时抛出（UPDATE WHERE version = ? 影响行数为0）
 */
public class OptimisticLockException extends RuntimeException {
    private final String entityType;
    private final String entityId;
    private final Long expectedVersion;

    public OptimisticLockException(String entityType, String entityId, Long expectedVersion) {
        super(String.format("乐观锁冲突: %s[id=%s, version=%d] 已被其他操作修改",
            entityType, entityId, expectedVersion));
        this.entityType = entityType;
        this.entityId = entityId;
        this.expectedVersion = expectedVersion;
    }

    public String getEntityType() {
        return entityType;
    }

    public String getEntityId() {
        return entityId;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }
}
