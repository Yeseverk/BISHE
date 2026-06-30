package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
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
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class JsonStore implements PlatformStore {
    private final ObjectMapper mapper;
    private final Path dataDir;
    private final List<Map<String, Object>> recoveryEvents = new ArrayList<>();

    public JsonStore(AppProperties properties) {
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.dataDir = Path.of(properties.getDataDir());
    }

    public synchronized List<Lead> readLeads() {
        return readList("leads.json", new TypeReference<>() {});
    }

    public synchronized void writeLeads(List<Lead> leads) {
        List<Lead> existing = readLeads();
        Map<String, Lead> existingMap = existing.stream()
            .collect(Collectors.toMap(Lead::getId, l -> l));

        // 对比并递增版本
        for (Lead lead : leads) {
            Lead old = existingMap.get(lead.getId());
            if (old != null && hasLeadChanged(old, lead)) {
                long currentVersion = lead.getVersion();
                lead.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (lead.getVersion() == 0) {
                lead.setVersion(1L);
            }
        }

        writeList("leads.json", leads);
    }

    private boolean hasLeadChanged(Lead old, Lead current) {
        return !java.util.Objects.equals(old.getTitle(), current.getTitle()) ||
               !java.util.Objects.equals(old.getStatus(), current.getStatus()) ||
               !java.util.Objects.equals(old.getContact(), current.getContact()) ||
               !java.util.Objects.equals(old.getSummary(), current.getSummary()) ||
               !java.util.Objects.equals(old.getOwner(), current.getOwner());
    }

    public synchronized List<Quote> readQuotes() {
        return readList("quotes.json", new TypeReference<>() {});
    }

    public synchronized void writeQuotes(List<Quote> quotes) {
        List<Quote> existing = readQuotes();
        Map<String, Quote> existingMap = existing.stream()
            .collect(Collectors.toMap(Quote::getId, q -> q));

        // 对比并递增版本
        for (Quote quote : quotes) {
            Quote old = existingMap.get(quote.getId());
            if (old != null && hasQuoteChanged(old, quote)) {
                long currentVersion = quote.getVersion();
                quote.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (quote.getVersion() == 0) {
                quote.setVersion(1L);
            }
        }

        writeList("quotes.json", quotes);
    }

    private boolean hasQuoteChanged(Quote old, Quote current) {
        return !java.util.Objects.equals(old.getTotalAmount(), current.getTotalAmount()) ||
               !java.util.Objects.equals(old.getBaseAmount(), current.getBaseAmount()) ||
               !java.util.Objects.equals(old.getPackageType(), current.getPackageType());
    }

    public synchronized List<ServiceOrder> readOrders() {
        return readList("orders.json", new TypeReference<>() {});
    }

    public synchronized void writeOrders(List<ServiceOrder> orders) {
        List<ServiceOrder> existing = readOrders();
        Map<String, ServiceOrder> existingMap = existing.stream()
            .collect(Collectors.toMap(ServiceOrder::getId, o -> o));

        // 对比并递增版本
        for (ServiceOrder order : orders) {
            ServiceOrder old = existingMap.get(order.getId());
            if (old != null && hasOrderChanged(old, order)) {
                long currentVersion = order.getVersion();
                order.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (order.getVersion() == 0) {
                order.setVersion(1L);
            }
        }

        writeList("orders.json", orders);
    }

    private boolean hasOrderChanged(ServiceOrder old, ServiceOrder current) {
        return !java.util.Objects.equals(old.getStatus(), current.getStatus()) ||
               !java.util.Objects.equals(old.getPaidAmount(), current.getPaidAmount()) ||
               !java.util.Objects.equals(old.getUnpaidAmount(), current.getUnpaidAmount()) ||
               !java.util.Objects.equals(old.getCurrentStage(), current.getCurrentStage()) ||
               !java.util.Objects.equals(old.getProgressPercent(), current.getProgressPercent());
    }

    public synchronized List<Payment> readPayments() {
        return readList("payments.json", new TypeReference<>() {});
    }

    public synchronized void writePayments(List<Payment> payments) {
        List<Payment> existing = readPayments();
        Map<String, Payment> existingMap = existing.stream()
            .collect(Collectors.toMap(Payment::getId, p -> p));

        // 对比并递增版本
        for (Payment payment : payments) {
            Payment old = existingMap.get(payment.getId());
            if (old != null && hasPaymentChanged(old, payment)) {
                long currentVersion = payment.getVersion();
                payment.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (payment.getVersion() == 0) {
                payment.setVersion(1L);
            }
        }

        writeList("payments.json", payments);
    }

    private boolean hasPaymentChanged(Payment old, Payment current) {
        return !java.util.Objects.equals(old.getStatus(), current.getStatus()) ||
               !java.util.Objects.equals(old.getAmount(), current.getAmount()) ||
               !java.util.Objects.equals(old.getTransactionNo(), current.getTransactionNo());
    }

    public synchronized List<Refund> readRefunds() {
        return readList("refunds.json", new TypeReference<>() {});
    }

    public synchronized void writeRefunds(List<Refund> refunds) {
        List<Refund> existing = readRefunds();
        Map<String, Refund> existingMap = existing.stream()
            .collect(Collectors.toMap(Refund::getId, r -> r));

        // 对比并递增版本
        for (Refund refund : refunds) {
            Refund old = existingMap.get(refund.getId());
            if (old != null && hasRefundChanged(old, refund)) {
                long currentVersion = refund.getVersion();
                refund.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (refund.getVersion() == 0) {
                refund.setVersion(1L);
            }
        }

        writeList("refunds.json", refunds);
    }

    private boolean hasRefundChanged(Refund old, Refund current) {
        return !java.util.Objects.equals(old.getStatus(), current.getStatus()) ||
               !java.util.Objects.equals(old.getApprovedAmount(), current.getApprovedAmount()) ||
               !java.util.Objects.equals(old.getReviewedBy(), current.getReviewedBy());
    }

    public synchronized List<DeliverableFile> readDeliverables() {
        return readList("deliverables.json", new TypeReference<>() {});
    }

    public synchronized void writeDeliverables(List<DeliverableFile> deliverables) {
        writeList("deliverables.json", deliverables);
    }

    public synchronized List<ProjectTemplate> readTemplates() {
        return readList("templates.json", new TypeReference<>() {});
    }

    public synchronized void writeTemplates(List<ProjectTemplate> templates) {
        writeList("templates.json", templates);
    }

    public synchronized List<OperationLog> readLogs() {
        return readList("operation-logs.json", new TypeReference<>() {});
    }

    public synchronized void writeLogs(List<OperationLog> logs) {
        writeList("operation-logs.json", logs);
    }

    public synchronized List<NotificationItem> readNotifications() {
        return readList("notifications.json", new TypeReference<>() {});
    }

    public synchronized void writeNotifications(List<NotificationItem> notifications) {
        writeList("notifications.json", notifications);
    }

    public synchronized List<AfterSalesTicket> readTickets() {
        return readList("after-sales-tickets.json", new TypeReference<>() {});
    }

    public synchronized void writeTickets(List<AfterSalesTicket> tickets) {
        List<AfterSalesTicket> existing = readTickets();
        Map<String, AfterSalesTicket> existingMap = existing.stream()
            .collect(Collectors.toMap(AfterSalesTicket::getId, t -> t));

        // 对比并递增版本
        for (AfterSalesTicket ticket : tickets) {
            AfterSalesTicket old = existingMap.get(ticket.getId());
            if (old != null && hasTicketChanged(old, ticket)) {
                long currentVersion = ticket.getVersion();
                ticket.setVersion(currentVersion == 0 ? 2L : currentVersion + 1);
            } else if (ticket.getVersion() == 0) {
                ticket.setVersion(1L);
            }
        }

        writeList("after-sales-tickets.json", tickets);
    }

    private boolean hasTicketChanged(AfterSalesTicket old, AfterSalesTicket current) {
        return !java.util.Objects.equals(old.getStatus(), current.getStatus()) ||
               !java.util.Objects.equals(old.getResolution(), current.getResolution()) ||
               !java.util.Objects.equals(old.getResolvedAt(), current.getResolvedAt());
    }

    public synchronized List<AdminUser> readAdminUsers() {
        return readList("admin-users.json", new TypeReference<>() {});
    }

    public synchronized AdminUser readAdminUserByTokenHash(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return null;
        }
        return readAdminUsers().stream()
                .filter(user -> tokenHash.equals(user.getTokenHash()))
                .findFirst()
                .orElse(null);
    }

    public synchronized void writeAdminUsers(List<AdminUser> users) {
        writeList("admin-users.json", users);
    }

    public synchronized List<ContentBlock> readContentBlocks() {
        return readList("content-blocks.json", new TypeReference<>() {});
    }

    public synchronized void writeContentBlocks(List<ContentBlock> blocks) {
        writeList("content-blocks.json", blocks);
    }

    public synchronized List<QuoteRule> readQuoteRules() {
        return readList("quote-rules.json", new TypeReference<>() {});
    }

    public synchronized void writeQuoteRules(List<QuoteRule> rules) {
        writeList("quote-rules.json", rules);
    }

    public synchronized List<StylePreset> readStylePresets() {
        return readList("style-presets.json", new TypeReference<>() {});
    }

    public synchronized void writeStylePresets(List<StylePreset> presets) {
        writeList("style-presets.json", presets);
    }

    public synchronized List<StudentAccount> readStudentAccounts() {
        return readList("student-accounts.json", new TypeReference<>() {});
    }

    public synchronized StudentAccount readStudentAccountByTokenHash(String tokenHash) {
        if (tokenHash == null || tokenHash.isBlank()) {
            return null;
        }
        return readStudentAccounts().stream()
                .filter(account -> tokenHash.equals(account.getTokenHash()))
                .findFirst()
                .orElse(null);
    }

    @Override
    public synchronized StudentAccount migrateLegacyStudentToken(String rawToken, String tokenHash) {
        if (rawToken == null || rawToken.isBlank() || tokenHash == null || tokenHash.isBlank()) {
            return null;
        }
        List<StudentAccount> accounts = readStudentAccounts();
        StudentAccount matched = accounts.stream()
                .filter(account -> account.getTokenHash() == null || account.getTokenHash().isBlank())
                .filter(account -> rawToken.equals(account.getToken()))
                .findFirst()
                .orElse(null);
        if (matched == null) {
            return null;
        }
        matched.setToken(null);
        matched.setTokenHash(tokenHash);
        writeStudentAccounts(accounts);
        return matched;
    }

    public synchronized void writeStudentAccounts(List<StudentAccount> accounts) {
        writeList("student-accounts.json", accounts);
    }

    public synchronized List<ServicePackage> readServicePackages() {
        return readList("service-packages.json", new TypeReference<>() {});
    }

    public synchronized void writeServicePackages(List<ServicePackage> packages) {
        writeList("service-packages.json", packages);
    }

    public synchronized List<SchoolRequirement> readSchoolRequirements() {
        return readList("school-requirements.json", new TypeReference<>() {});
    }

    public synchronized void writeSchoolRequirements(List<SchoolRequirement> requirements) {
        writeList("school-requirements.json", requirements);
    }

    public synchronized List<BackupSnapshot> readBackupSnapshots() {
        return readList("backup-snapshots.json", new TypeReference<>() {});
    }

    public synchronized void writeBackupSnapshots(List<BackupSnapshot> snapshots) {
        writeList("backup-snapshots.json", snapshots);
    }

    public synchronized List<TrafficEvent> readTrafficEvents() {
        return readList("traffic-events.json", new TypeReference<>() {});
    }

    public synchronized void writeTrafficEvents(List<TrafficEvent> events) {
        writeList("traffic-events.json", events);
    }

    public synchronized List<Map<String, Object>> recoveryEvents() {
        List<Map<String, Object>> copy = new ArrayList<>();
        for (Map<String, Object> event : recoveryEvents) {
            copy.add(new LinkedHashMap<>(event));
        }
        return copy;
    }

    private <T> List<T> readList(String fileName, TypeReference<List<T>> type) {
        try {
            Files.createDirectories(dataDir);
            Path file = dataDir.resolve(fileName);
            if (!Files.exists(file)) {
                writeEmptyList(file);
                return new ArrayList<>();
            }
            String json = Files.readString(file, StandardCharsets.UTF_8);
            if (json == null || json.isBlank()) {
                writeEmptyList(file);
                return new ArrayList<>();
            }
            try {
                return mapper.readValue(json, type);
            } catch (IOException exception) {
                return recoverList(fileName, file, type, exception);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("读取数据文件失败: " + fileName, exception);
        }
    }

    private <T> void writeList(String fileName, List<T> data) {
        Path tempFile = null;
        try {
            Files.createDirectories(dataDir);
            Path file = dataDir.resolve(fileName);
            backupExisting(fileName, file);
            tempFile = Files.createTempFile(dataDir, fileName + ".", ".tmp");
            mapper.writerWithDefaultPrettyPrinter().writeValue(tempFile.toFile(), data);
            try {
                Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(tempFile, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("写入数据文件失败: " + fileName, exception);
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException ignored) {
                }
            }
        }
    }

    private <T> List<T> recoverList(String fileName, Path file, TypeReference<List<T>> type, IOException originalException) throws IOException {
        Path backup = backupPath(file);
        if (Files.exists(backup)) {
            try {
                String backupJson = Files.readString(backup, StandardCharsets.UTF_8);
                List<T> recovered = mapper.readValue(backupJson, type);
                Files.copy(backup, file, StandardCopyOption.REPLACE_EXISTING);
                recordRecovery("RESTORED_FROM_BACKUP", fileName, "已从本地备份恢复", null);
                return recovered;
            } catch (IOException backupException) {
                recordRecovery("BACKUP_RESTORE_FAILED", fileName, backupException.getMessage(), null);
            }
        }

        Path corruptDir = dataDir.resolve("corrupt");
        Files.createDirectories(corruptDir);
        Path quarantined = corruptDir.resolve(fileName + "." + System.currentTimeMillis() + ".corrupt");
        if (Files.exists(file)) {
            Files.move(file, quarantined, StandardCopyOption.REPLACE_EXISTING);
        }
        writeEmptyList(file);
        recordRecovery("QUARANTINED_AND_INITIALIZED", fileName, originalException.getMessage(), quarantined.toAbsolutePath().toString());
        return new ArrayList<>();
    }

    private void backupExisting(String fileName, Path file) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Files.copy(file, backupPath(file), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            recordRecovery("BACKUP_WRITE_SKIPPED", fileName, exception.getMessage(), null);
        }
    }

    private Path backupPath(Path file) {
        return file.resolveSibling(file.getFileName().toString() + ".bak");
    }

    private void writeEmptyList(Path file) throws IOException {
        Files.writeString(file, "[]", StandardCharsets.UTF_8);
    }

    private void recordRecovery(String action, String fileName, String message, String path) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("action", action);
        event.put("file", fileName);
        event.put("message", message == null ? "" : message);
        event.put("path", path == null ? "" : path);
        event.put("createdAt", java.time.LocalDateTime.now().toString());
        recoveryEvents.add(0, event);
        if (recoveryEvents.size() > 100) {
            recoveryEvents.subList(100, recoveryEvents.size()).clear();
        }
    }

    @Override
    public void updateLeadWithVersion(Lead lead) {
        // JSON模式降级为全表读写
        List<Lead> leads = readLeads();
        for (int i = 0; i < leads.size(); i++) {
            if (leads.get(i).getId().equals(lead.getId())) {
                leads.set(i, lead);
                writeLeads(leads);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("线索不存在");
    }

    @Override
    public void updateOrderWithVersion(ServiceOrder order) {
        List<ServiceOrder> orders = readOrders();
        for (int i = 0; i < orders.size(); i++) {
            if (orders.get(i).getId().equals(order.getId())) {
                orders.set(i, order);
                writeOrders(orders);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("订单不存在");
    }

    @Override
    public void updatePaymentWithVersion(Payment payment) {
        List<Payment> payments = readPayments();
        for (int i = 0; i < payments.size(); i++) {
            if (payments.get(i).getId().equals(payment.getId())) {
                payments.set(i, payment);
                writePayments(payments);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("支付记录不存在");
    }

    @Override
    public void updateRefundWithVersion(Refund refund) {
        List<Refund> refunds = readRefunds();
        for (int i = 0; i < refunds.size(); i++) {
            if (refunds.get(i).getId().equals(refund.getId())) {
                refunds.set(i, refund);
                writeRefunds(refunds);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("退款记录不存在");
    }

    @Override
    public void updateTicketWithVersion(AfterSalesTicket ticket) {
        List<AfterSalesTicket> tickets = readTickets();
        for (int i = 0; i < tickets.size(); i++) {
            if (tickets.get(i).getId().equals(ticket.getId())) {
                tickets.set(i, ticket);
                writeTickets(tickets);
                return;
            }
        }
        throw new IllegalArgumentException("售后工单不存在");
    }

    @Override
    public void writePaymentCallback(String paymentId, String transactionNo, java.math.BigDecimal amount, String result, String payloadMasked, java.time.LocalDateTime receivedAt) {
        // JSON模式不需要流水表
    }

    @Override
    public void writeOrderStatusEvent(String orderId, String fromStatus, String toStatus, String operatorAdminId) {
        // JSON模式不需要流水表
    }

    @Override
    public void updatePaymentStatus(String paymentId, Long expectedVersion,
                                     com.bishe.platform.model.PaymentStatus status,
                                     String transactionNo, java.time.LocalDateTime paidAt) {
        List<Payment> payments = readPayments();
        for (Payment payment : payments) {
            if (payment.getId().equals(paymentId)) {
                if (payment.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("Payment", paymentId, expectedVersion);
                }
                payment.setStatus(status);
                payment.setTransactionNo(transactionNo);
                payment.setPaidAt(paidAt);
                payment.setVersion(payment.getVersion() + 1);
                writePayments(payments);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("支付记录不存在");
    }

    @Override
    public void updateOrderPayment(String orderId, Long expectedVersion,
                                    java.math.BigDecimal paidAmount, java.math.BigDecimal unpaidAmount) {
        List<ServiceOrder> orders = readOrders();
        for (ServiceOrder order : orders) {
            if (order.getId().equals(orderId)) {
                if (order.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("ServiceOrder", orderId, expectedVersion);
                }
                order.setPaidAmount(paidAmount);
                order.setUnpaidAmount(unpaidAmount);
                order.setVersion(order.getVersion() + 1);
                order.setUpdatedAt(java.time.LocalDateTime.now());
                writeOrders(orders);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("订单不存在");
    }

    @Override
    public void updateOrderStatus(String orderId, Long expectedVersion,
                                   com.bishe.platform.model.OrderStatus newStatus) {
        List<ServiceOrder> orders = readOrders();
        for (ServiceOrder order : orders) {
            if (order.getId().equals(orderId)) {
                if (order.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("ServiceOrder", orderId, expectedVersion);
                }
                order.setStatus(newStatus);
                order.setVersion(order.getVersion() + 1);
                order.setUpdatedAt(java.time.LocalDateTime.now());
                writeOrders(orders);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("订单不存在");
    }

    @Override
    public void updateOrderStatusAndProgress(String orderId, Long expectedVersion,
                                             com.bishe.platform.model.OrderStatus newStatus,
                                             String currentStage, int progressPercent) {
        List<ServiceOrder> orders = readOrders();
        for (ServiceOrder order : orders) {
            if (order.getId().equals(orderId)) {
                if (order.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("ServiceOrder", orderId, expectedVersion);
                }
                order.setStatus(newStatus);
                order.setCurrentStage(currentStage);
                order.setProgressPercent(progressPercent);
                order.setVersion(order.getVersion() + 1);
                order.setUpdatedAt(java.time.LocalDateTime.now());
                writeOrders(orders);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("订单不存在");
    }

    @Override
    public void updateLeadStatus(String leadId, Long expectedVersion,
                                  com.bishe.platform.model.LeadStatus newStatus) {
        List<Lead> leads = readLeads();
        for (Lead lead : leads) {
            if (lead.getId().equals(leadId)) {
                if (lead.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("Lead", leadId, expectedVersion);
                }
                lead.setStatus(newStatus);
                lead.setVersion(lead.getVersion() + 1);
                lead.setUpdatedAt(java.time.LocalDateTime.now());
                writeLeads(leads);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("线索不存在");
    }

    @Override
    public void updateRefundReview(String refundId, Long expectedVersion, String status,
                                    java.math.BigDecimal approvedAmount, String reviewedByAdminId) {
        List<Refund> refunds = readRefunds();
        for (Refund refund : refunds) {
            if (refund.getId().equals(refundId)) {
                if (refund.getVersion() != expectedVersion) {
                    throw new com.bishe.platform.common.OptimisticLockException("Refund", refundId, expectedVersion);
                }
                refund.setStatus(status);
                refund.setApprovedAmount(approvedAmount);
                refund.setReviewedBy(reviewedByAdminId);
                refund.setReviewedAt(java.time.LocalDateTime.now());
                refund.setVersion(refund.getVersion() + 1);
                writeRefunds(refunds);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("退款记录不存在");
    }

    @Override
    public void appendLeadLog(String leadId, String logContent) {
        // JSON模式降级：读全部→追加→写全部
        List<Lead> leads = readLeads();
        for (Lead lead : leads) {
            if (lead.getId().equals(leadId)) {
                lead.getCommunicationLogs().add(java.time.LocalDateTime.now() + " " + logContent);
                lead.setUpdatedAt(java.time.LocalDateTime.now());
                writeLeads(leads);
                return;
            }
        }
        throw new com.bishe.platform.common.NotFoundException("线索不存在");
    }

    @Override
    public synchronized IdempotencyService.IdempotencyRecord readIdempotencyKey(String scope, String keyHash) {
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        return readList("idempotency-keys.json", new TypeReference<List<IdempotencyService.IdempotencyRecord>>() {})
                .stream()
                .filter(record -> scope.equals(record.scope()))
                .filter(record -> keyHash.equals(record.keyHash()))
                .filter(record -> record.expiresAt() == null || record.expiresAt().isAfter(now))
                .findFirst()
                .orElse(null);
    }

    @Override
    public synchronized void writeIdempotencyKey(IdempotencyService.IdempotencyRecord record) {
        List<IdempotencyService.IdempotencyRecord> records =
                readList("idempotency-keys.json", new TypeReference<>() {});
        records.removeIf(existing -> record.scope().equals(existing.scope())
                && record.keyHash().equals(existing.keyHash()));
        records.add(0, record);
        writeList("idempotency-keys.json", records);
    }
}
