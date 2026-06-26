package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import com.bishe.platform.model.OrderStatus;
import com.bishe.platform.model.Quote;
import com.bishe.platform.model.ServiceOrder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderService {
    private final PlatformStore store;
    private final LeadService leadService;
    private final QuoteService quoteService;
    private final AuditService auditService;
    private final DistributedLockService lockService;

    public OrderService(PlatformStore store, LeadService leadService, QuoteService quoteService,
                       AuditService auditService, DistributedLockService lockService) {
        this.store = store;
        this.leadService = leadService;
        this.quoteService = quoteService;
        this.auditService = auditService;
        this.lockService = lockService;
    }

    public ServiceOrder create(String leadId, String quoteId) {
        return store.inTransaction(() -> createInTransaction(leadId, quoteId));
    }

    private ServiceOrder createInTransaction(String leadId, String quoteId) {
        Lead lead = leadService.get(leadId);
        Quote quote = quoteService.get(quoteId);
        List<ServiceOrder> orders = store.readOrders();
        for (ServiceOrder existing : orders) {
            if (leadId.equals(existing.getLeadId()) && quoteId.equals(existing.getQuoteId())) {
                auditService.log(AuditContext.currentActor(), "CREATE_ORDER_IDEMPOTENT", "order", existing.getId(), "重复创建订单请求已返回已有订单");
                return existing;
            }
        }
        ServiceOrder order = new ServiceOrder();
        order.setId(IdGenerator.next("ORDER"));
        order.setLeadId(leadId);
        order.setQuoteId(quoteId);
        order.setTitle(lead.getTitle());
        order.setCustomerContact(lead.getContact());
        order.setTotalAmount(quote.getTotalAmount());
        order.setPaidAmount(BigDecimal.ZERO);
        order.setUnpaidAmount(quote.getTotalAmount());
        order.setStatus(OrderStatus.REQUIREMENT_CONFIRMING);
        order.setMilestones(List.of("需求确认", "项目准备", "阶段演示", "尾款支付", "完整交付", "售后支持"));
        order.setDeliveryDeadline(LocalDateTime.now().plusDays(deadlineDays(lead.getDeadline())));
        order.setCreatedAt(LocalDateTime.now());
        order.setUpdatedAt(LocalDateTime.now());
        orders.add(0, order);
        store.writeOrders(orders);

        // 记录初始状态
        store.writeOrderStatusEvent(order.getId(), null, OrderStatus.REQUIREMENT_CONFIRMING.name(), AuditContext.currentActor());

        leadService.updateStatus(leadId, LeadStatus.CONVERTED);
        auditService.log(AuditContext.currentActor(), "CREATE_ORDER", "order", order.getId(), "线索转订单：" + order.getTitle());
        auditService.notify("admin", "ORDER_CREATED", "订单已创建", order.getTitle(), "IMPORTANT");
        return order;
    }

    public List<ServiceOrder> list() {
        return store.readOrders();
    }

    public ServiceOrder get(String id) {
        String cleanId = cleanText(id, 40);
        return store.readOrders().stream()
                .filter(order -> order.getId().equals(cleanId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("订单不存在"));
    }

    public ServiceOrder getByPublicNumber(String number) {
        String cleanNumber = cleanText(number, 40);
        return store.readOrders().stream()
                .filter(order -> order.getId().equals(cleanNumber) || order.getLeadId().equals(cleanNumber))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("订单不存在，请确认编号是否已转为订单"));
    }

    public ServiceOrder updatePayment(String orderId, BigDecimal amount) {
        // 使用分布式锁保护订单支付更新
        String lockKey = "order:payment:" + orderId;
        return lockService.withLock(lockKey, () ->
            store.inTransaction(() -> updatePaymentInTransaction(orderId, amount))
        );
    }

    private ServiceOrder updatePaymentInTransaction(String orderId, BigDecimal amount) {
        String cleanOrderId = cleanText(orderId, 40);
        BigDecimal cleanAmount = cleanAmount(amount);

        ServiceOrder order = get(cleanOrderId);
        BigDecimal paidAmount = order.getPaidAmount() == null ? BigDecimal.ZERO : order.getPaidAmount();
        BigDecimal totalAmount = order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount();

        if (paidAmount.add(cleanAmount).compareTo(totalAmount) > 0) {
            throw new IllegalArgumentException("订单收款不能超过订单总价");
        }

        BigDecimal newPaidAmount = paidAmount.add(cleanAmount);
        BigDecimal newUnpaidAmount = totalAmount.subtract(newPaidAmount);

        String oldStatus = order.getStatus() == null ? "NEW" : order.getStatus().name();
        OrderStatus newStatus;

        if (newPaidAmount.compareTo(totalAmount) >= 0) {
            newStatus = OrderStatus.IN_PROGRESS;
            newUnpaidAmount = BigDecimal.ZERO;
        } else {
            newStatus = OrderStatus.DEPOSIT_PAID;
        }

        // 使用乐观锁更新订单金额
        Long expectedVersion = order.getVersion();
        store.updateOrderPayment(cleanOrderId, expectedVersion, newPaidAmount, newUnpaidAmount);

        // 如果状态需要改变，同步更新状态和进度
        if (!oldStatus.equals(newStatus.name())) {
            ServiceOrder updatedOrder = get(cleanOrderId);
            Long newVersion = updatedOrder.getVersion();

            // 根据新状态计算进度（使用统一的applyProgress逻辑）
            ServiceOrder tempOrder = new ServiceOrder();
            tempOrder.setStatus(newStatus);
            applyProgress(tempOrder, newStatus);
            String currentStage = tempOrder.getCurrentStage();
            int progressPercent = tempOrder.getProgressPercent();

            store.updateOrderStatusAndProgress(cleanOrderId, newVersion, newStatus, currentStage, progressPercent);

            String actorId = AuditContext.currentActor();
            String operatorId = (actorId == null || actorId.isEmpty() || !actorId.startsWith("USR-")) ? null : actorId;
            store.writeOrderStatusEvent(cleanOrderId, oldStatus, newStatus.name(), operatorId);
        }

        auditService.log("system", "UPDATE_ORDER_PAYMENT", "order", cleanOrderId, "订单收款增加 " + cleanAmount);

        // 重新读取最新订单返回
        return get(cleanOrderId);
    }

    public ServiceOrder updateStatus(String orderId, OrderStatus status) {
        return store.inTransaction(() -> updateStatusInTransaction(orderId, status));
    }

    private ServiceOrder updateStatusInTransaction(String orderId, OrderStatus status) {
        ServiceOrder order = get(orderId);
        String oldStatus = order.getStatus() == null ? "NEW" : order.getStatus().name();
        String newStatus = status.name();

        order.setStatus(status);
        applyProgress(order, status);
        store.updateOrderWithVersion(order);

        // 记录状态变更历史
        String actorId = AuditContext.currentActor();
        String operatorId = (actorId == null || actorId.isEmpty() || !actorId.startsWith("USR-")) ? null : actorId;
        store.writeOrderStatusEvent(orderId, oldStatus, newStatus, operatorId);

        auditService.log(AuditContext.currentActor(), "UPDATE_ORDER_STATUS", "order", orderId, "订单状态更新为 " + status);
        auditService.notify("admin", "ORDER_STATUS_UPDATED", "订单进度已更新", orderId + " / " + order.getCurrentStage(), "INFO");
        return order;
    }

    private void applyProgress(ServiceOrder order, OrderStatus status) {
        switch (status) {
            case REQUIREMENT_CONFIRMING -> {
                order.setCurrentStage("需求确认");
                order.setProgressPercent(10);
            }
            case DEPOSIT_PAID -> {
                order.setCurrentStage("订金已付");
                order.setProgressPercent(24);
            }
            case IN_PROGRESS -> {
                order.setCurrentStage("开发/整理中");
                order.setProgressPercent(46);
            }
            case DEMO_READY -> {
                order.setCurrentStage("阶段演示");
                order.setProgressPercent(66);
            }
            case FINAL_PAYMENT_PENDING -> {
                order.setCurrentStage("待支付尾款");
                order.setProgressPercent(76);
            }
            case DELIVERED -> {
                order.setCurrentStage("完整交付");
                order.setProgressPercent(88);
            }
            case AFTER_SALES -> {
                order.setCurrentStage("售后支持");
                order.setProgressPercent(94);
            }
            case COMPLETED -> {
                order.setCurrentStage("已完成");
                order.setProgressPercent(100);
            }
            case REFUNDED -> {
                order.setCurrentStage("已退款");
                order.setProgressPercent(100);
            }
        }
    }

    private long deadlineDays(String deadline) {
        if (deadline == null) {
            return 30;
        }
        if (deadline.contains("7")) {
            return 7;
        }
        if (deadline.contains("15")) {
            return 15;
        }
        if (deadline.contains("45")) {
            return 45;
        }
        return 30;
    }

    private BigDecimal cleanAmount(BigDecimal amount) {
        if (amount == null) {
            throw new IllegalArgumentException("支付金额不能为空");
        }
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额必须大于 0");
        }
        return normalized;
    }

    private String cleanText(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }
}
