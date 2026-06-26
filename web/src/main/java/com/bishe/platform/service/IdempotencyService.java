package com.bishe.platform.service;

import com.bishe.platform.common.BadRequestException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.function.Function;

/**
 * 幂等性服务
 * 提供基于数据库的分布式幂等保证
 */
@Service
public class IdempotencyService {
    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);
    private static final int DEFAULT_EXPIRY_HOURS = 24;

    private final PlatformStore store;
    private final DistributedLockService lockService;
    private final ObjectMapper objectMapper;

    public IdempotencyService(PlatformStore store, DistributedLockService lockService, ObjectMapper objectMapper) {
        this.store = store;
        this.lockService = lockService;
        this.objectMapper = objectMapper;
    }

    /**
     * 执行幂等操作
     *
     * @param scope 幂等范围（如 "lead"）
     * @param idempotencyKey 客户端提供的幂等键
     * @param request 请求对象
     * @param creator 资源创建函数
     * @return 资源结果（新建或已存在）
     */
    public <T, R> R executeIdempotent(String scope, String idempotencyKey, T request,
                                      Function<T, IdempotentResult<R>> creator,
                                      Function<String, R> existingResourceLoader) {
        String keyHash = hashString(idempotencyKey);
        String requestHash = hashObject(request);
        String lockKey = "idempotency:" + scope + ":" + keyHash;

        return lockService.withLock(lockKey, () -> store.inTransaction(() -> {
            // 检查幂等键是否已存在
            IdempotencyRecord existing = store.readIdempotencyKey(scope, keyHash);

            if (existing != null) {
                // 检查请求体是否一致
                if (!requestHash.equals(existing.requestHash())) {
                    log.warn("幂等键冲突 - scope: {}, keyHash: {}", scope, keyHash);
                    throw new BadRequestException("幂等键已存在但请求内容不一致");
                }

                // 返回已创建的资源
                log.info("幂等键命中 - scope: {}, resourceId: {}", scope, existing.resourceId());
                return existingResourceLoader.apply(existing.resourceId());
            }

            // 创建新资源
            IdempotentResult<R> result = creator.apply(request);

            // 保存幂等记录
            LocalDateTime expiresAt = LocalDateTime.now().plusHours(DEFAULT_EXPIRY_HOURS);
            store.writeIdempotencyKey(new IdempotencyRecord(
                scope,
                keyHash,
                requestHash,
                result.resourceType(),
                result.resourceId(),
                LocalDateTime.now(),
                expiresAt
            ));

            log.info("幂等记录已创建 - scope: {}, resourceId: {}", scope, result.resourceId());
            return result.resource();
        }));
    }

    private String hashString(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    private String hashObject(Object obj) {
        try {
            String json = objectMapper.writeValueAsString(obj);
            return hashString(json);
        } catch (Exception e) {
            throw new RuntimeException("Failed to serialize request for hashing", e);
        }
    }

    /**
     * 幂等操作结果
     */
    public static class IdempotentResult<R> {
        private final String resourceType;
        private final String resourceId;
        private final R resource;

        public IdempotentResult(String resourceType, String resourceId, R resource) {
            this.resourceType = resourceType;
            this.resourceId = resourceId;
            this.resource = resource;
        }

        public String resourceType() {
            return resourceType;
        }

        public String resourceId() {
            return resourceId;
        }

        public R resource() {
            return resource;
        }
    }

    /**
     * 幂等记录
     */
    public record IdempotencyRecord(
        String scope,
        String keyHash,
        String requestHash,
        String resourceType,
        String resourceId,
        LocalDateTime createdAt,
        LocalDateTime expiresAt
    ) {}
}
