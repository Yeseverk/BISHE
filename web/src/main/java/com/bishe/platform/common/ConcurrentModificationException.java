package com.bishe.platform.common;

/**
 * 并发修改冲突异常
 * 当乐观锁检测到版本冲突时抛出（HTTP 409）
 */
public class ConcurrentModificationException extends RuntimeException {

    private final String resourceType;
    private final String resourceId;
    private final Long expectedVersion;

    public ConcurrentModificationException(String resourceType, String resourceId, Long expectedVersion) {
        super(String.format("并发冲突：%s[%s]的版本已被其他操作修改（期望版本=%d）",
            resourceType, resourceId, expectedVersion));
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.expectedVersion = expectedVersion;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }

    public Long getExpectedVersion() {
        return expectedVersion;
    }
}
