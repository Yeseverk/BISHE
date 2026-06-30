package com.bishe.platform.service;

import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.model.BackupSnapshot;
import com.bishe.platform.model.ContentBlock;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.NotificationItem;
import com.bishe.platform.model.OperationLog;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ProjectTemplate;
import com.bishe.platform.model.Quote;
import com.bishe.platform.model.QuoteRule;
import com.bishe.platform.model.Refund;
import com.bishe.platform.model.SchoolRequirement;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.ServicePackage;
import com.bishe.platform.model.StylePreset;
import com.bishe.platform.model.StudentAccount;
import com.bishe.platform.model.TrafficEvent;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public interface PlatformStore {
    List<Lead> readLeads();
    void writeLeads(List<Lead> leads);
    void updateLeadWithVersion(Lead lead);

    List<Quote> readQuotes();
    void writeQuotes(List<Quote> quotes);

    List<ServiceOrder> readOrders();
    void writeOrders(List<ServiceOrder> orders);
    void updateOrderWithVersion(ServiceOrder order);

    List<Payment> readPayments();
    void writePayments(List<Payment> payments);
    void updatePaymentWithVersion(Payment payment);

    List<Refund> readRefunds();
    void writeRefunds(List<Refund> refunds);
    void updateRefundWithVersion(Refund refund);

    List<DeliverableFile> readDeliverables();
    void writeDeliverables(List<DeliverableFile> deliverables);

    List<ProjectTemplate> readTemplates();
    void writeTemplates(List<ProjectTemplate> templates);

    List<OperationLog> readLogs();
    void writeLogs(List<OperationLog> logs);

    List<NotificationItem> readNotifications();
    void writeNotifications(List<NotificationItem> notifications);

    List<AfterSalesTicket> readTickets();
    void writeTickets(List<AfterSalesTicket> tickets);
    void updateTicketWithVersion(AfterSalesTicket ticket);

    List<AdminUser> readAdminUsers();
    AdminUser readAdminUserByTokenHash(String tokenHash);
    void writeAdminUsers(List<AdminUser> users);

    List<ContentBlock> readContentBlocks();
    void writeContentBlocks(List<ContentBlock> blocks);

    List<QuoteRule> readQuoteRules();
    void writeQuoteRules(List<QuoteRule> rules);

    List<StylePreset> readStylePresets();
    void writeStylePresets(List<StylePreset> presets);

    List<StudentAccount> readStudentAccounts();
    StudentAccount readStudentAccountByTokenHash(String tokenHash);
    default StudentAccount migrateLegacyStudentToken(String rawToken, String tokenHash) {
        return null;
    }
    void writeStudentAccounts(List<StudentAccount> accounts);

    List<ServicePackage> readServicePackages();
    void writeServicePackages(List<ServicePackage> packages);

    List<SchoolRequirement> readSchoolRequirements();
    void writeSchoolRequirements(List<SchoolRequirement> requirements);

    List<BackupSnapshot> readBackupSnapshots();
    void writeBackupSnapshots(List<BackupSnapshot> snapshots);

    List<TrafficEvent> readTrafficEvents();
    void writeTrafficEvents(List<TrafficEvent> events);

    void writePaymentCallback(String paymentId, String transactionNo, BigDecimal amount, String result, String payloadMasked, LocalDateTime receivedAt);

    void writeOrderStatusEvent(String orderId, String fromStatus, String toStatus, String operatorAdminId);

    // 单实体乐观锁更新方法
    void updatePaymentStatus(String paymentId, Long expectedVersion, com.bishe.platform.model.PaymentStatus status,
                             String transactionNo, LocalDateTime paidAt);

    void updateOrderPayment(String orderId, Long expectedVersion, BigDecimal paidAmount, BigDecimal unpaidAmount);

    void updateOrderStatus(String orderId, Long expectedVersion, com.bishe.platform.model.OrderStatus newStatus);

    void updateOrderStatusAndProgress(String orderId, Long expectedVersion, com.bishe.platform.model.OrderStatus newStatus,
                                      String currentStage, int progressPercent);

    void updateLeadStatus(String leadId, Long expectedVersion, com.bishe.platform.model.LeadStatus newStatus);

    void updateRefundReview(String refundId, Long expectedVersion, String status,
                            BigDecimal approvedAmount, String reviewedByAdminId);

    void appendLeadLog(String leadId, String logContent);

    // 幂等性支持
    IdempotencyService.IdempotencyRecord readIdempotencyKey(String scope, String keyHash);
    void writeIdempotencyKey(IdempotencyService.IdempotencyRecord record);

    default List<Map<String, Object>> recoveryEvents() {
        return List.of();
    }

    default <T> T inTransaction(Supplier<T> supplier) {
        return supplier.get();
    }
}
