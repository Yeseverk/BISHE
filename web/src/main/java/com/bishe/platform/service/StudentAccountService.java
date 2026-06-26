package com.bishe.platform.service;

import com.bishe.platform.common.ForbiddenException;
import com.bishe.platform.common.UnauthorizedException;
import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.StudentAccount;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class StudentAccountService {
    private final PlatformStore store;
    private final AuditService auditService;
    private final VerificationCodeService verificationCodeService;

    public StudentAccountService(PlatformStore store, AuditService auditService, VerificationCodeService verificationCodeService) {
        this.store = store;
        this.auditService = auditService;
        this.verificationCodeService = verificationCodeService;
    }

    /**
     * 学生登录（带验证码）
     * @param contact 联系方式
     * @param displayName 显示名称
     * @param verificationCode 验证码
     * @return 学生账户（含token）
     */
    public StudentAccount login(String contact, String displayName, String verificationCode) {
        // 验证验证码
        if (!verificationCodeService.verifyCode(contact, verificationCode)) {
            throw new com.bishe.platform.common.BadRequestException("验证码错误或已失效");
        }
        return login(contact, displayName);
    }

    /**
     * 学生登录（无验证码 - 仅演示模式）
     * 生产环境应禁用此方法，强制使用验证码登录
     */
    public StudentAccount login(String contact, String displayName) {
        String normalized = normalize(contact);
        if (normalized.isBlank()) {
            throw new com.bishe.platform.common.BadRequestException("请填写联系方式后再登录账户中心");
        }
        List<StudentAccount> accounts = store.readStudentAccounts();
        StudentAccount account = accounts.stream()
                .filter(item -> normalized.equals(item.getContact()))
                .findFirst()
                .orElseGet(() -> {
                    StudentAccount created = new StudentAccount();
                    created.setId(IdGenerator.next("STU"));
                    created.setContact(normalized);
                    String token = IdGenerator.next("STU-TOKEN");
                    created.setToken(token);
                    created.setTokenHash(hashToken(token));
                    created.setCreatedAt(LocalDateTime.now());
                    accounts.add(0, created);
                    auditService.notify("system", "STUDENT_ACCOUNT_CREATED", "学生账户已创建", PrivacySanitizer.maskContact(normalized), "INFO");
                    return created;
                });
        if (account.getToken() == null || account.getToken().isBlank()) {
            String token = IdGenerator.next("STU-TOKEN");
            account.setToken(token);
            account.setTokenHash(hashToken(token));
        } else if (account.getTokenHash() == null || account.getTokenHash().isBlank()) {
            account.setTokenHash(hashToken(account.getToken()));
        }
        account.setDisplayName(defaultText(cleanText(displayName, 30), defaultText(account.getDisplayName(), PrivacySanitizer.maskContact(normalized))));
        account.setLastLoginAt(LocalDateTime.now());
        store.writeStudentAccounts(accounts);
        auditService.log(account.getDisplayName(), "STUDENT_LOGIN", "student-account", account.getId(), PrivacySanitizer.maskContact(normalized));
        return account;
    }

    public synchronized Map<String, Object> portal(String token) {
        return portal(token, false);
    }

    public synchronized Map<String, Object> portalForLogin(String token) {
        return portal(token, true);
    }

    private Map<String, Object> portal(String token, boolean includeSessionToken) {
        StudentAccount account = resolve(token);
        List<Lead> leads = store.readLeads().stream()
                .filter(lead -> account.getContact().equals(normalize(lead.getContact())))
                .sorted(Comparator.comparing(Lead::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        List<String> leadIds = leads.stream().map(Lead::getId).toList();
        List<ServiceOrder> orders = store.readOrders().stream()
                .filter(order -> account.getContact().equals(normalize(order.getCustomerContact())) || leadIds.contains(order.getLeadId()))
                .sorted(Comparator.comparing(ServiceOrder::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        List<String> orderIds = orders.stream().map(ServiceOrder::getId).toList();
        List<Payment> payments = store.readPayments().stream()
                .filter(payment -> orderIds.contains(payment.getOrderId()))
                .toList();
        List<DeliverableFile> files = store.readDeliverables().stream()
                .filter(file -> orderIds.contains(file.getOrderId()))
                .toList();
        List<AfterSalesTicket> tickets = store.readTickets().stream()
                .filter(ticket -> orderIds.contains(ticket.getOrderId()))
                .toList();
        List<Map<String, Object>> notices = buildNotices(leads, orders, payments, files, tickets);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("leads", leads.size());
        stats.put("orders", orders.size());
        stats.put("paidPayments", payments.stream().filter(payment -> payment.getStatus() != null && "PAID".equals(payment.getStatus().name())).count());
        stats.put("files", files.size());
        stats.put("tickets", tickets.size());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("account", publicAccount(account, includeSessionToken ? token : null));
        result.put("stats", stats);
        result.put("leads", leads.stream().map(this::publicLead).toList());
        result.put("orders", orders.stream().map(this::publicOrder).toList());
        result.put("payments", payments.stream().map(this::publicPayment).toList());
        result.put("files", files);
        result.put("tickets", tickets);
        result.put("notices", notices);
        return result;
    }

    private StudentAccount publicAccount(StudentAccount account, String sessionToken) {
        StudentAccount view = new StudentAccount();
        view.setId(account.getId());
        view.setContact(PrivacySanitizer.maskContact(account.getContact()));
        view.setDisplayName(account.getDisplayName());
        view.setToken(sessionToken);
        view.setStatus(account.getStatus());
        view.setLastLoginAt(account.getLastLoginAt());
        view.setCreatedAt(account.getCreatedAt());
        view.setVersion(account.getVersion());
        return view;
    }

    private Lead publicLead(Lead lead) {
        Lead view = new Lead();
        view.setId(lead.getId());
        view.setTitle(lead.getTitle());
        view.setSummary(lead.getSummary());
        view.setProjectType(lead.getProjectType());
        view.setVisualStyle(lead.getVisualStyle());
        view.setTechStack(lead.getTechStack());
        view.setModules(lead.getModules());
        view.setDeliverables(lead.getDeliverables());
        view.setDeadline(lead.getDeadline());
        view.setBudgetIntent(lead.getBudgetIntent());
        view.setSchoolRequirement(lead.getSchoolRequirement());
        view.setContact(PrivacySanitizer.maskContact(lead.getContact()));
        view.setComplexity(lead.getComplexity());
        view.setQualityScore(lead.getQualityScore());
        view.setQualityLevel(lead.getQualityLevel());
        view.setStatus(lead.getStatus());
        view.setOwner(null);
        view.setInternalWorkOrder(null);
        view.setRiskTags(List.of());
        view.setCommunicationLogs(List.of());
        view.setCreatedAt(lead.getCreatedAt());
        view.setUpdatedAt(lead.getUpdatedAt());
        view.setVersion(lead.getVersion());
        return view;
    }

    private ServiceOrder publicOrder(ServiceOrder order) {
        ServiceOrder view = new ServiceOrder();
        view.setId(order.getId());
        view.setLeadId(order.getLeadId());
        view.setQuoteId(order.getQuoteId());
        view.setTitle(order.getTitle());
        view.setCustomerContact(PrivacySanitizer.maskContact(order.getCustomerContact()));
        view.setTotalAmount(order.getTotalAmount());
        view.setPaidAmount(order.getPaidAmount());
        view.setUnpaidAmount(order.getUnpaidAmount());
        view.setStatus(order.getStatus());
        view.setCurrentStage(order.getCurrentStage());
        view.setProgressPercent(order.getProgressPercent());
        view.setMilestones(order.getMilestones());
        view.setDeliveryDeadline(order.getDeliveryDeadline());
        view.setCreatedAt(order.getCreatedAt());
        view.setUpdatedAt(order.getUpdatedAt());
        view.setVersion(order.getVersion());
        return view;
    }

    private Payment publicPayment(Payment payment) {
        Payment view = new Payment();
        view.setId(payment.getId());
        view.setOrderId(payment.getOrderId());
        view.setPaymentType(payment.getPaymentType());
        view.setChannel(payment.getChannel());
        view.setClientRequestId(payment.getClientRequestId());
        view.setAmount(payment.getAmount());
        view.setStatus(payment.getStatus());
        view.setTransactionNo(payment.getTransactionNo());
        view.setCallbackPayload(null);
        view.setCreatedAt(payment.getCreatedAt());
        view.setPaidAt(payment.getPaidAt());
        view.setVersion(payment.getVersion());
        return view;
    }

    public synchronized StudentAccount requireOrderAccess(String token, ServiceOrder order) {
        StudentAccount account = resolve(token);
        if (order == null || order.getId() == null || order.getId().isBlank()) {
            throw new com.bishe.platform.common.NotFoundException("订单不存在");
        }
        String accountContact = account.getContact();
        String orderContact = normalize(order.getCustomerContact());
        List<String> accountLeadIds = store.readLeads().stream()
                .filter(lead -> accountContact.equals(normalize(lead.getContact())))
                .map(Lead::getId)
                .toList();
        boolean ownsByContact = accountContact.equals(orderContact);
        boolean ownsByLead = accountLeadIds.contains(order.getLeadId());
        if (!ownsByContact && !ownsByLead) {
            throw new ForbiddenException("当前账户无权访问该订单资料");
        }
        return account;
    }

    private List<Map<String, Object>> buildNotices(List<Lead> leads, List<ServiceOrder> orders, List<Payment> payments, List<DeliverableFile> files, List<AfterSalesTicket> tickets) {
        List<Map<String, Object>> notices = new ArrayList<>();
        if (leads.isEmpty()) {
            notices.add(notice("INFO", "还没有关联需求", "使用提交需求时的联系方式登录，系统会自动聚合你的方案、订单和交付记录。", "提交方案评估", "cyan"));
        }
        orders.stream()
                .sorted(Comparator.comparing(ServiceOrder::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(3)
                .forEach(order -> {
                    if (order.getUnpaidAmount() != null && order.getUnpaidAmount().compareTo(BigDecimal.ZERO) > 0) {
                        notices.add(notice("PAYMENT", "待确认下一笔款项", order.getTitle() + " 当前阶段为 " + order.getCurrentStage() + "，待支付 " + order.getUnpaidAmount() + " 元。", "进入支付确认", "gold"));
                    } else {
                        notices.add(notice("ORDER", "订单正在推进", order.getTitle() + " 已进入 " + order.getCurrentStage() + "，进度 " + order.getProgressPercent() + "%。", "查看订单进度", "green"));
                    }
                });
        payments.stream()
                .filter(payment -> payment.getStatus() != null && "PAID".equals(payment.getStatus().name()))
                .sorted(Comparator.comparing(Payment::getPaidAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(2)
                .forEach(payment -> notices.add(notice("PAID", "付款已确认", payment.getPaymentType() + " 支付单 " + payment.getId() + " 已入账，金额 " + payment.getAmount() + " 元。", "查看支付记录", "green")));
        files.stream()
                .sorted(Comparator.comparing(DeliverableFile::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(3)
                .forEach(file -> notices.add(notice("FILE", "交付资料已更新", file.getStage() + " 新增 " + file.getFileName() + "，上传人：" + file.getUploadedBy() + "。", "查看资料", "cyan")));
        tickets.stream()
                .filter(ticket -> ticket.getStatus() == null || !"RESOLVED".equals(ticket.getStatus()))
                .sorted(Comparator.comparing(AfterSalesTicket::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(3)
                .forEach(ticket -> notices.add(notice("SUPPORT", "售后工单处理中", ticket.getTitle() + " 当前状态：" + ticket.getStatus() + "，处理人：" + ticket.getHandler() + "。", "查看售后", "pink")));
        return notices.stream().limit(8).toList();
    }

    private Map<String, Object> notice(String type, String title, String content, String action, String tone) {
        Map<String, Object> notice = new LinkedHashMap<>();
        notice.put("type", type);
        notice.put("title", title);
        notice.put("content", content);
        notice.put("action", action);
        notice.put("tone", tone);
        return notice;
    }

    private StudentAccount resolve(String token) {
        if (token == null || token.isBlank()) {
            throw new UnauthorizedException("账户令牌无效");
        }
        String cleanToken = token.trim();
        String submittedHash = hashToken(cleanToken);
        return store.readStudentAccounts().stream()
                .filter(account -> tokenMatches(account, cleanToken, submittedHash))
                .filter(account -> "ACTIVE".equals(account.getStatus()))
                .findFirst()
                .orElseThrow(() -> new UnauthorizedException("账户令牌无效"));
    }

    private String normalize(String value) {
        return cleanText(value, 80).toLowerCase();
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String cleanText(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    private boolean tokenMatches(StudentAccount account, String rawToken, String submittedHash) {
        if (account.getTokenHash() != null && !account.getTokenHash().isBlank()) {
            return constantEquals(account.getTokenHash(), submittedHash);
        }
        if (account.getToken() != null && !account.getToken().isBlank()) {
            return constantEquals(account.getToken(), rawToken);
        }
        return false;
    }

    private String hashToken(String token) {
        if (token == null || token.isBlank()) {
            return "";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(token.trim().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("当前运行环境不支持 SHA-256", exception);
        }
    }

    private boolean constantEquals(String first, String second) {
        if (first == null || second == null) {
            return false;
        }
        return MessageDigest.isEqual(first.getBytes(StandardCharsets.UTF_8), second.getBytes(StandardCharsets.UTF_8));
    }
}
