package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.PaymentStatus;
import com.bishe.platform.model.ProjectTemplate;
import com.bishe.platform.model.Refund;
import com.bishe.platform.model.ServiceOrder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OperationsService {
    private static final Set<String> ALLOWED_FILE_EXTENSIONS = Set.of(
            "doc", "docx", "pdf", "png", "jpg", "jpeg", "zip", "rar", "7z", "sql", "md", "txt"
    );

    private final PlatformStore store;
    private final AuditService auditService;

    public OperationsService(PlatformStore store, AuditService auditService) {
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized DeliverableFile addDeliverable(String orderId, String fileName, String fileType, String stage, String uploadedBy) {
        return store.inTransaction(() -> addDeliverableInTransaction(orderId, fileName, fileType, stage, uploadedBy));
    }

    private DeliverableFile addDeliverableInTransaction(String orderId, String fileName, String fileType, String stage, String uploadedBy) {
        String cleanOrderId = cleanText(orderId, 40);
        requireOrder(cleanOrderId);
        DeliverableFile file = new DeliverableFile();
        file.setId(IdGenerator.next("FILE"));
        file.setOrderId(cleanOrderId);
        file.setFileName(sanitizeFileName(defaultText(cleanText(fileName, 120), "项目资料.zip")));
        file.setFileType(normalizeFileType(fileType));
        file.setFileUrl("/files/" + file.getId());
        file.setFileSize(0L);
        file.setStage(defaultText(cleanText(stage, 40), "完整交付"));
        file.setUploadedBy(defaultText(cleanText(uploadedBy, 30), "运营"));
        file.setCreatedAt(LocalDateTime.now());
        List<DeliverableFile> files = store.readDeliverables();
        files.add(0, file);
        store.writeDeliverables(files);
        auditService.log(file.getUploadedBy(), "ADD_DELIVERABLE", "deliverable", file.getId(), file.getOrderId() + " / " + file.getStage());
        auditService.notify("admin", "DELIVERABLE_ADDED", "交付资料已登记", file.getFileName(), "INFO");
        return file;
    }

    public List<DeliverableFile> deliverables() {
        return store.readDeliverables();
    }

    public synchronized Refund requestRefund(String paymentId, String orderId, BigDecimal amount, String reason) {
        return store.inTransaction(() -> requestRefundInTransaction(paymentId, orderId, amount, reason));
    }

    private Refund requestRefundInTransaction(String paymentId, String orderId, BigDecimal amount, String reason) {
        String cleanPaymentId = cleanText(paymentId, 40);
        String cleanOrderId = cleanText(orderId, 40);
        Payment payment = requirePayment(cleanPaymentId);
        requireOrder(cleanOrderId);
        if (!cleanOrderId.equals(payment.getOrderId())) {
            throw new IllegalArgumentException("退款订单与支付单不匹配");
        }
        BigDecimal requestAmount = cleanAmount(amount, "退款金额必须大于 0");
        if (payment.getStatus() != PaymentStatus.PAID) {
            throw new IllegalArgumentException("仅已支付成功的支付单允许申请退款");
        }
        if (payment.getAmount() != null && requestAmount.compareTo(payment.getAmount()) > 0) {
            throw new IllegalArgumentException("退款金额不能超过支付金额");
        }
        for (Refund existing : store.readRefunds()) {
            if (cleanPaymentId.equals(existing.getPaymentId()) && "PENDING_REVIEW".equals(existing.getStatus())) {
                throw new IllegalArgumentException("该支付单已有待审核退款申请");
            }
        }
        Refund refund = new Refund();
        refund.setId(IdGenerator.next("REFUND"));
        refund.setPaymentId(cleanPaymentId);
        refund.setOrderId(cleanOrderId);
        refund.setRequestAmount(requestAmount);
        refund.setReason(defaultText(cleanText(reason, 160), "用户申请退款"));
        refund.setStatus("PENDING_REVIEW");
        refund.setCreatedAt(LocalDateTime.now());
        List<Refund> refunds = store.readRefunds();
        refunds.add(0, refund);
        store.writeRefunds(refunds);
        auditService.log(AuditContext.currentActor(), "REQUEST_REFUND", "refund", refund.getId(), "申请退款 " + refund.getRequestAmount());
        auditService.notify("admin", "REFUND_REQUESTED", "退款申请待审核", refund.getOrderId() + " / " + refund.getRequestAmount(), "WARNING");
        return refund;
    }

    public Refund reviewRefund(String refundId, BigDecimal approvedAmount, String reviewer, boolean approved) {
        return store.inTransaction(() -> reviewRefundInTransaction(refundId, approvedAmount, reviewer, approved));
    }

    private Refund reviewRefundInTransaction(String refundId, BigDecimal approvedAmount, String reviewer, boolean approved) {
        String cleanRefundId = cleanText(refundId, 40);
        Refund refund = store.readRefunds().stream()
                .filter(r -> r.getId().equals(cleanRefundId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("退款记录不存在"));

        if (!"PENDING_REVIEW".equals(refund.getStatus())) {
            throw new IllegalArgumentException("退款已审核，不可重复处理");
        }

        BigDecimal normalizedApproved = approved ? cleanAmount(approvedAmount, "通过退款时审批金额必须大于 0") : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (approved && normalizedApproved.compareTo(refund.getRequestAmount()) > 0) {
            throw new IllegalArgumentException("审批退款金额不能超过申请金额");
        }

        String newStatus = approved ? "APPROVED" : "REJECTED";
        Long expectedVersion = refund.getVersion();
        String reviewerAdminId = AuditContext.currentActor();

        // 使用单实体乐观锁更新
        store.updateRefundReview(cleanRefundId, expectedVersion, newStatus, normalizedApproved, reviewerAdminId);

        auditService.log(reviewerAdminId, "REVIEW_REFUND", "refund", cleanRefundId, newStatus + " / " + normalizedApproved);
        auditService.notify("admin", "REFUND_REVIEWED", "退款审核已处理", cleanRefundId + " / " + newStatus, "INFO");

        // 重新读取更新后的退款记录
        return store.readRefunds().stream()
                .filter(r -> r.getId().equals(cleanRefundId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("退款记录更新后读取失败"));
    }

    public List<Refund> refunds() {
        return store.readRefunds();
    }

    public synchronized List<ProjectTemplate> templates() {
        return store.inTransaction(this::templatesInTransaction);
    }

    private List<ProjectTemplate> templatesInTransaction() {
        List<ProjectTemplate> templates = store.readTemplates();
        if (!templates.isEmpty()) {
            return templates;
        }
        templates = seedTemplates();
        store.writeTemplates(templates);
        return templates;
    }

    public synchronized Map<String, Object> analytics() {
        var leads = store.readLeads();
        var quotes = store.readQuotes();
        var orders = store.readOrders();
        var payments = store.readPayments();
        var refunds = store.readRefunds();
        var deliverables = store.readDeliverables();
        var tickets = store.readTickets();
        var templates = templates();

        BigDecimal paidRevenue = payments.stream()
                .filter(payment -> payment.getStatus() != null && "PAID".equals(payment.getStatus().name()))
                .map(payment -> payment.getAmount() == null ? BigDecimal.ZERO : payment.getAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal unpaidRevenue = orders.stream()
                .map(order -> order.getUnpaidAmount() == null ? BigDecimal.ZERO : order.getUnpaidAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refundRequested = refunds.stream()
                .map(refund -> refund.getRequestAmount() == null ? BigDecimal.ZERO : refund.getRequestAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalOrderAmount = orders.stream()
                .map(order -> order.getTotalAmount() == null ? BigDecimal.ZERO : order.getTotalAmount())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal averageOrderAmount = orders.isEmpty()
                ? BigDecimal.ZERO
                : totalOrderAmount.divide(BigDecimal.valueOf(orders.size()), 0, java.math.RoundingMode.HALF_UP);

        Map<String, Long> leadStatus = new LinkedHashMap<>();
        leads.forEach(lead -> leadStatus.merge(String.valueOf(lead.getStatus()), 1L, Long::sum));

        Map<String, Long> orderStatus = new LinkedHashMap<>();
        orders.forEach(order -> orderStatus.merge(String.valueOf(order.getStatus()), 1L, Long::sum));

        Map<String, Long> techStacks = new LinkedHashMap<>();
        leads.forEach(lead -> techStacks.merge(defaultText(lead.getTechStack(), "未填写"), 1L, Long::sum));

        List<Map<String, Object>> funnel = List.of(
                stage("需求提交", leads.size()),
                stage("已生成报价", quotes.size()),
                stage("已转订单", orders.size()),
                stage("已支付记录", payments.stream().filter(payment -> payment.getStatus() != null && "PAID".equals(payment.getStatus().name())).count()),
                stage("已登记交付", deliverables.size())
        );

        Map<String, Object> finance = new LinkedHashMap<>();
        finance.put("paidRevenue", paidRevenue);
        finance.put("unpaidRevenue", unpaidRevenue);
        finance.put("refundRequested", refundRequested);
        finance.put("averageOrderAmount", averageOrderAmount);

        Map<String, Object> delivery = new LinkedHashMap<>();
        delivery.put("deliverables", deliverables.size());
        delivery.put("templates", templates.size());
        delivery.put("refunds", refunds.size());
        delivery.put("afterSalesTickets", tickets.size());
        delivery.put("openTickets", tickets.stream().filter(ticket -> !"RESOLVED".equals(ticket.getStatus())).count());
        delivery.put("urgentLeads", leads.stream().filter(lead -> lead.getRiskTags() != null && lead.getRiskTags().contains("工期紧急")).count());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("funnel", funnel);
        result.put("finance", finance);
        result.put("delivery", delivery);
        result.put("leadStatus", leadStatus);
        result.put("orderStatus", orderStatus);
        result.put("techStacks", techStacks);
        return result;
    }

    public synchronized AfterSalesTicket createTicket(String orderId, String category, String title, String content, String priority) {
        return store.inTransaction(() -> createTicketInTransaction(orderId, category, title, content, priority));
    }

    private AfterSalesTicket createTicketInTransaction(String orderId, String category, String title, String content, String priority) {
        String cleanOrderId = cleanText(orderId, 40);
        requireOrder(cleanOrderId);
        AfterSalesTicket ticket = new AfterSalesTicket();
        ticket.setId(IdGenerator.next("TICKET"));
        ticket.setOrderId(cleanOrderId);
        ticket.setCategory(defaultText(cleanText(category, 30), "运行问题"));
        ticket.setTitle(defaultText(cleanText(title, 80), "售后支持请求"));
        ticket.setContent(defaultText(cleanText(content, 500), ""));
        ticket.setPriority(normalizePriority(priority));
        ticket.setStatus("OPEN");
        ticket.setCreatedAt(LocalDateTime.now());
        ticket.setUpdatedAt(LocalDateTime.now());
        List<AfterSalesTicket> tickets = store.readTickets();
        tickets.add(0, ticket);
        store.writeTickets(tickets);
        auditService.log("student", "CREATE_AFTER_SALES_TICKET", "ticket", ticket.getId(), ticket.getOrderId() + " / " + ticket.getTitle());
        auditService.notify("admin", "AFTER_SALES_TICKET", "新的售后工单", ticket.getOrderId() + " / " + ticket.getTitle(), "WARNING");
        return ticket;
    }

    public List<AfterSalesTicket> tickets() {
        return store.readTickets();
    }

    public AfterSalesTicket handleTicket(String ticketId, String status, String handler, String resolution) {
        return store.inTransaction(() -> handleTicketInTransaction(ticketId, status, handler, resolution));
    }

    private AfterSalesTicket handleTicketInTransaction(String ticketId, String status, String handler, String resolution) {
        String cleanTicketId = cleanText(ticketId, 40);
        AfterSalesTicket ticket = store.readTickets().stream()
                .filter(t -> t.getId().equals(cleanTicketId))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("售后工单不存在"));

        ticket.setStatus(normalizeTicketStatus(status));
        ticket.setHandler(defaultText(cleanText(handler, 30), "客服"));
        ticket.setResolution(defaultText(cleanText(resolution, 300), ticket.getResolution()));
        ticket.setUpdatedAt(LocalDateTime.now());
        if ("RESOLVED".equals(ticket.getStatus())) {
            ticket.setResolvedAt(LocalDateTime.now());
        }

        store.updateTicketWithVersion(ticket);
        auditService.log(ticket.getHandler(), "HANDLE_AFTER_SALES_TICKET", "ticket", cleanTicketId, ticket.getStatus() + " / " + ticket.getResolution());
        auditService.notify("admin", "AFTER_SALES_HANDLED", "售后工单已更新", cleanTicketId + " / " + ticket.getStatus(), "INFO");
        return ticket;
    }

    private List<ProjectTemplate> seedTemplates() {
        List<ProjectTemplate> templates = new ArrayList<>();
        templates.add(template("TPL-CAMPUS-TRADE", "校园二手交易展示模板", "校园二手交易平台", "Spring Boot + Vue3 + Element Plus + MySQL",
                List.of("登录注册", "商品发布", "订单管理", "评论留言", "统计报表"),
                "user、goods、order、comment、favorite、notice",
                "暗色数据首页、商品卡片流、订单管理台、统计看板",
                "源码、SQL、运行说明、数据库说明、答辩演示稿"));
        templates.add(template("TPL-SSM-LAB", "实验室预约稳妥模板", "实验室设备预约系统", "SSM + JSP + Bootstrap + MySQL",
                List.of("设备档案", "预约申请", "审核管理", "归还记录", "公告通知"),
                "user、equipment、reservation、approval、repair_log",
                "学院蓝登录页、预约列表、审核表单、设备详情",
                "源码、SQL、Tomcat 部署说明、源码结构说明"));
        templates.add(template("TPL-EXAM", "在线考试答辩模板", "在线考试管理系统", "Spring Boot + Thymeleaf + MySQL",
                List.of("题库管理", "试卷管理", "在线考试", "自动判分", "成绩分析"),
                "user、question、paper、exam_record、score",
                "商务系统首页、题库表格、考试页面、成绩图表",
                "源码、SQL、接口说明、答辩演示流程"));
        return templates;
    }

    private ProjectTemplate template(String id, String name, String type, String stack, List<String> modules, String database, String pages, String delivery) {
        ProjectTemplate template = new ProjectTemplate();
        template.setId(id);
        template.setTemplateName(name);
        template.setProjectType(type);
        template.setTechStack(stack);
        template.setDefaultModules(modules);
        template.setDatabaseTemplate(database);
        template.setPageTemplate(pages);
        template.setDeliveryTemplate(delivery);
        template.setCreatedAt(LocalDateTime.now());
        return template;
    }

    private Map<String, Object> stage(String name, long value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private ServiceOrder requireOrder(String orderId) {
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("订单编号不能为空");
        }
        return store.readOrders().stream()
                .filter(order -> orderId.equals(order.getId()))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("订单不存在"));
    }

    private Payment requirePayment(String paymentId) {
        if (paymentId.isBlank()) {
            throw new IllegalArgumentException("支付单编号不能为空");
        }
        return store.readPayments().stream()
                .filter(payment -> paymentId.equals(payment.getId()))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("支付单不存在"));
    }

    private BigDecimal cleanAmount(BigDecimal amount, String emptyMessage) {
        if (amount == null) {
            throw new IllegalArgumentException(emptyMessage);
        }
        BigDecimal normalized = amount.setScale(2, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(emptyMessage);
        }
        if (normalized.compareTo(BigDecimal.valueOf(99999)) > 0) {
            throw new IllegalArgumentException("金额超出允许范围");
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

    private String normalizeFileType(String value) {
        String type = cleanText(value, 30).toLowerCase(Locale.ROOT);
        if (type.equals("delivery") || type.equals("requirement") || type.equals("archive") || type.equals("material")) {
            return type;
        }
        return "archive";
    }

    private String sanitizeFileName(String value) {
        String fileName = cleanText(value, 120);
        if (fileName.isBlank()) {
            fileName = "项目资料.zip";
        }
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\") || fileName.contains(":")) {
            throw new IllegalArgumentException("文件名不能包含路径或特殊分隔符");
        }
        for (int index = 0; index < fileName.length(); index += 1) {
            if (Character.isISOControl(fileName.charAt(index))) {
                throw new IllegalArgumentException("文件名包含非法控制字符");
            }
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == fileName.length() - 1) {
            throw new IllegalArgumentException("文件名必须包含受支持的扩展名");
        }
        String extension = fileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_FILE_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException("文件类型不支持");
        }
        return fileName;
    }

    private String normalizePriority(String value) {
        String priority = cleanText(value, 20).toUpperCase(Locale.ROOT);
        if (priority.equals("LOW") || priority.equals("NORMAL") || priority.equals("HIGH") || priority.equals("URGENT")) {
            return priority;
        }
        return "NORMAL";
    }

    private String normalizeTicketStatus(String value) {
        String status = cleanText(value, 30).toUpperCase(Locale.ROOT);
        if (status.equals("OPEN") || status.equals("IN_PROGRESS") || status.equals("RESOLVED")) {
            return status;
        }
        throw new IllegalArgumentException("售后工单状态无效");
    }
}
