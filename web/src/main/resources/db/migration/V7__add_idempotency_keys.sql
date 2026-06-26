-- 创建幂等键表，用于实现真正的幂等性
-- 同一个幂等键只能创建一次资源，重复请求返回已创建的资源

CREATE TABLE idempotency_keys (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    scope VARCHAR(50) NOT NULL COMMENT '幂等范围，如: lead, payment',
    key_hash VARCHAR(64) NOT NULL COMMENT '幂等键的SHA-256哈希值',
    request_hash VARCHAR(64) NOT NULL COMMENT '请求体的SHA-256哈希值',
    resource_type VARCHAR(50) NOT NULL COMMENT '资源类型',
    resource_id VARCHAR(100) NOT NULL COMMENT '资源ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at DATETIME NOT NULL COMMENT '过期时间',
    UNIQUE KEY uk_scope_key_hash (scope, key_hash),
    INDEX idx_expires_at (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='幂等键表';
