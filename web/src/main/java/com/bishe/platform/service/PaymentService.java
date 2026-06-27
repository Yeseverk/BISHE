package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.PaymentStatus;
import com.bishe.platform.model.ServiceOrder;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class PaymentService {
    private final PlatformStore store;
    private final OrderService orderService;
    private final AuditService auditService;
    private final AppProperties properties;
    private final DistributedLockService lockService;

    public PaymentService(PlatformStore store, OrderService orderService, AuditService auditService,
                         AppProperties properties, DistributedLockService lockService) {
        this.store = store;
        this.orderService = orderService;
        this.auditService = auditService;
        this.properties = properties;
        this.lockService = lockService;
    }

    public Payment create(Payment payment) {
        String clientRequestId = cleanText(payment.getClientRequestId(), 80);
        // 使用分布式锁保护支付创建（按幂等键锁定，防止跨订单并发串改）
        String lockKey = clientRequestId.isBlank()
            ? "payment:create:order:" + payment.getOrderId()
            : "payment:create:request:" + clientRequestId;
        return lockService.withLock(lockKey, () ->
            store.inTransaction(() -> createInTransaction(payment))
        );
    }

    private Payment createInTransaction(Payment payment) {
        String orderId = cleanText(payment.getOrderId(), 40);
        ServiceOrder order = orderService.get(orderId);
        String paymentType = normalizePaymentType(payment.getPaymentType());
        String channel = normalizeChannel(payment.getChannel());
        String clientRequestId = cleanText(payment.getClientRequestId(), 80);
        BigDecimal amount = cleanAmount(payment.getAmount());
        Payment existingPayment = existingPayment(clientRequestId);
        if (existingPayment != null) {
            return validateIdempotentPayment(existingPayment, orderId, amount, paymentType, channel, clientRequestId);
        }
        if (order.getUnpaidAmount() == null || order.getUnpaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new com.bishe.platform.common.BadRequestException("订单已无待支付金额");
        }
        if (amount.compareTo(order.getUnpaidAmount()) > 0) {
            throw new com.bishe.platform.common.BadRequestException("支付金额不能超过订单待付金额");
        }

        // 幂等检查：依赖数据库唯一键 uk_payments_client_request
        // 如果 clientRequestId 重复，INSERT会因唯一键冲突失败
        // 此时捕获异常，重新读取已存在的支付单返回
        Payment newPayment = new Payment();
        newPayment.setId(IdGenerator.next("PAY"));
        newPayment.setOrderId(orderId);
        newPayment.setPaymentType(paymentType);
        newPayment.setChannel(channel);
        newPayment.setClientRequestId(clientRequestId);
        newPayment.setAmount(amount);
        newPayment.setStatus(PaymentStatus.PENDING);
        newPayment.setCreatedAt(LocalDateTime.now());

        try {
            List<Payment> payments = store.readPayments();
            payments.add(0, newPayment);
            store.writePayments(payments);
            auditService.log("system", "CREATE_PAYMENT", "payment", newPayment.getId(), newPayment.getPaymentType() + " / " + newPayment.getAmount());
            return newPayment;
        } catch (Exception e) {
            // 可能是唯一键冲突，重新读取已存在的支付单
            if (!clientRequestId.isBlank()) {
                Payment existing = existingPayment(clientRequestId);
                if (existing != null) {
                    return validateIdempotentPayment(existing, orderId, amount, paymentType, channel, clientRequestId);
                }
            }
            throw e;
        }
    }

    private Payment existingPayment(String clientRequestId) {
        if (clientRequestId == null || clientRequestId.isBlank()) {
            return null;
        }
        return store.readPayments().stream()
                .filter(payment -> clientRequestId.equals(payment.getClientRequestId()))
                .findFirst()
                .orElse(null);
    }

    private Payment validateIdempotentPayment(Payment existing, String orderId, BigDecimal amount,
                                              String paymentType, String channel, String clientRequestId) {
        if (!orderId.equals(existing.getOrderId())) {
            throw new com.bishe.platform.common.BadRequestException(
                    "幂等键 " + clientRequestId + " 已被订单 " + existing.getOrderId() + " 使用，不能复用到订单 " + orderId);
        }
        if (existing.getAmount() != null && amount.compareTo(existing.getAmount()) != 0) {
            throw new com.bishe.platform.common.BadRequestException(
                    "幂等键 " + clientRequestId + " 已存在，但金额不一致（已有：" + existing.getAmount() + "，当前：" + amount + "）");
        }
        if (existing.getPaymentType() != null && !paymentType.equals(existing.getPaymentType())) {
            throw new com.bishe.platform.common.BadRequestException(
                    "幂等键 " + clientRequestId + " 已存在，但支付类型不一致（已有：" + existing.getPaymentType() + "，当前：" + paymentType + "）");
        }
        if (existing.getChannel() != null && !channel.equals(existing.getChannel())) {
            throw new com.bishe.platform.common.BadRequestException(
                    "幂等键 " + clientRequestId + " 已存在，但支付渠道不一致（已有：" + existing.getChannel() + "，当前：" + channel + "）");
        }
        auditService.log("system", "CREATE_PAYMENT_IDEMPOTENT", "payment", existing.getId(), "幂等键已存在且参数一致，返回已有支付单");
        return existing;
    }

    public Payment simulatePaid(String paymentId) {
        // 先读取支付单获取金额
        Payment payment = store.readPayments().stream()
                .filter(p -> p.getId().equals(paymentId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("支付单不存在"));

        String transactionNo = IdGenerator.next("MOCK");
        String amount = payment.getAmount() == null ? "0" : payment.getAmount().toString();

        // 计算正确的HMAC签名
        String signature = calculateHmacSha256(
                properties.getPaymentCallbackSecret(),
                paymentId + transactionNo + amount
        );

        return handleCallback(Map.of(
                "paymentId", paymentId,
                "transactionNo", transactionNo,
                "amount", amount,
                "signature", signature
        ), true);
    }

    public Payment handleCallback(Map<String, String> payload) {
        return handleCallback(payload, false);
    }

    private Payment handleCallback(Map<String, String> payload, boolean skipAmountCheck) {
        String paymentId = cleanText(payload.getOrDefault("paymentId", ""), 40);
        if (paymentId.isBlank()) {
            throw new com.bishe.platform.common.BadRequestException("支付单ID不能为空");
        }

        // 按paymentId加分布式锁，防止并发回调冲突
        String lockKey = "payment:callback:" + paymentId;
        return lockService.withLock(lockKey, () -> {
            return store.inTransaction(() -> handleCallbackInTransaction(payload, skipAmountCheck));
        });
    }

    private Payment handleCallbackInTransaction(Map<String, String> payload, boolean skipAmountCheck) {
        String paymentId = cleanText(payload.getOrDefault("paymentId", ""), 40);
        String transactionNo = cleanText(payload.getOrDefault("transactionNo", ""), 80);
        String amount = payload.getOrDefault("amount", "0");
        String signature = payload.getOrDefault("signature", "");

        // 先校验签名
        String expectedSignature = calculateHmacSha256(
            properties.getPaymentCallbackSecret(),
            paymentId + transactionNo + amount
        );
        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8))) {
            throw new com.bishe.platform.common.BadRequestException("支付回调签名无效");
        }

        Payment payment = store.readPayments().stream()
                .filter(p -> p.getId().equals(paymentId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("支付单不存在"));

        if (!transactionNo.isBlank()) {
            boolean duplicateTransaction = store.readPayments().stream()
                    .anyMatch(p -> !p.getId().equals(paymentId)
                            && p.getStatus() == PaymentStatus.PAID
                            && transactionNo.equals(p.getTransactionNo()));
            if (duplicateTransaction) {
                throw new com.bishe.platform.common.BadRequestException("支付交易号已被其他支付单使用");
            }
        }

        if (!skipAmountCheck) {
            BigDecimal callbackAmount = parseCallbackAmount(payload.get("amount"));
            if (payment.getAmount() == null || payment.getAmount().compareTo(callbackAmount) != 0) {
                throw new com.bishe.platform.common.BadRequestException("支付回调金额不匹配");
            }
        }

        if (payment.getStatus() == PaymentStatus.PAID) {
            // 已支付状态：检查参数是否一致
            if (!transactionNo.isBlank() && !transactionNo.equals(payment.getTransactionNo())) {
                throw new com.bishe.platform.common.BadRequestException("支付单已完成但交易号不一致");
            }
            if (!skipAmountCheck) {
                BigDecimal callbackAmount = parseCallbackAmount(payload.get("amount"));
                if (payment.getAmount().compareTo(callbackAmount) != 0) {
                    throw new com.bishe.platform.common.BadRequestException("支付单已完成但金额不一致");
                }
            }
            auditService.log("system", "PAYMENT_CALLBACK_DUPLICATE", "payment", paymentId, "重复支付回调已忽略，交易号：" + payment.getTransactionNo());
            return payment;
        }

        // 使用乐观锁更新支付状态
        LocalDateTime paidAt = LocalDateTime.now();
        String finalTransactionNo = transactionNo.isBlank() ? IdGenerator.next("CALLBACK") : transactionNo;
        Long expectedVersion = payment.getVersion();

        try {
            store.updatePaymentStatus(paymentId, expectedVersion, PaymentStatus.PAID, finalTransactionNo, paidAt);
        } catch (com.bishe.platform.common.OptimisticLockException e) {
            // 乐观锁冲突：重新读取支付单，如果已支付且参数一致，返回成功
            Payment reloaded = store.readPayments().stream()
                .filter(p -> p.getId().equals(paymentId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("支付单不存在"));

            if (reloaded.getStatus() == PaymentStatus.PAID) {
                if (!transactionNo.isBlank() && !transactionNo.equals(reloaded.getTransactionNo())) {
                    throw new com.bishe.platform.common.BadRequestException("并发冲突后支付单已完成但交易号不一致");
                }
                if (!skipAmountCheck) {
                    BigDecimal callbackAmount = parseCallbackAmount(payload.get("amount"));
                    if (reloaded.getAmount().compareTo(callbackAmount) != 0) {
                        throw new com.bishe.platform.common.BadRequestException("并发冲突后支付单已完成但金额不一致");
                    }
                }
                auditService.log("system", "PAYMENT_CALLBACK_CONFLICT_RESOLVED", "payment", paymentId, "乐观锁冲突但参数一致，返回成功");
                return reloaded;
            }
            // 如果仍未支付，抛出原始异常
            throw e;
        }

        // 更新订单金额
        orderService.updatePayment(payment.getOrderId(), payment.getAmount());

        // 写入流水表（对账用）
        store.writePaymentCallback(
            paymentId,
            finalTransactionNo,
            parseCallbackAmount(amount),
            "SUCCESS",
            maskPayload(payload),
            paidAt
        );

        auditService.log("system", "PAYMENT_CALLBACK", "payment", paymentId, "支付回调处理完成，交易号：" + finalTransactionNo);
        auditService.notify("admin", "PAYMENT_PAID", "用户支付成功", payment.getOrderId() + " / " + payment.getAmount(), "IMPORTANT");

        // 重新读取更新后的支付单返回
        return store.readPayments().stream()
            .filter(p -> p.getId().equals(paymentId))
            .findFirst()
            .orElseThrow(() -> new IllegalStateException("支付单更新后读取失败"));
    }

    public List<Payment> list() {
        return store.readPayments();
    }

    private BigDecimal cleanAmount(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("支付金额不能为空");
        }
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额必须大于 0");
        }
        if (normalized.compareTo(BigDecimal.valueOf(99999)) > 0) {
            throw new IllegalArgumentException("支付金额超出允许范围");
        }
        return normalized;
    }

    private BigDecimal parseCallbackAmount(String value) {
        try {
            return cleanAmount(value == null ? null : new BigDecimal(value.trim()));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("支付回调金额格式错误");
        }
    }

    private String normalizePaymentType(String value) {
        String type = cleanText(value, 40).toLowerCase(Locale.ROOT);
        if (type.equals("deposit") || type.equals("final_payment") || type.equals("consulting") || type.equals("extra")) {
            return type;
        }
        throw new com.bishe.platform.common.BadRequestException("支付类型无效");
    }

    private String normalizeChannel(String value) {
        String channel = cleanText(value, 20).toUpperCase(Locale.ROOT);
        if (channel.isBlank()) {
            return "WECHAT";
        }
        if (channel.equals("WECHAT") || channel.equals("ALIPAY") || channel.equals("BANK") || channel.equals("MOCK")) {
            return channel;
        }
        throw new com.bishe.platform.common.BadRequestException("支付渠道无效");
    }

    private String cleanText(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    private String maskPayload(Map<String, String> payload) {
        Map<String, String> safePayload = new LinkedHashMap<>(payload);
        if (safePayload.containsKey("signature")) {
            safePayload.put("signature", "***");
        }
        return safePayload.toString();
    }

    private String calculateHmacSha256(String secret, String data) {
        if (secret == null || secret.isBlank()) {
            throw new com.bishe.platform.common.BadRequestException("支付回调密钥未配置");
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec keySpec = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
            mac.init(keySpec);
            byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC计算失败", e);
        }
    }
}
