package com.bishe.platform.controller;

import com.bishe.platform.common.ApiResponse;
import com.bishe.platform.dto.OrderCreateRequest;
import com.bishe.platform.dto.PaymentCreateRequest;
import com.bishe.platform.dto.QuoteCreateRequest;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.BackupSnapshot;
import com.bishe.platform.model.ContentBlock;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import com.bishe.platform.model.NotificationItem;
import com.bishe.platform.model.OperationLog;
import com.bishe.platform.model.OrderStatus;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ProjectTemplate;
import com.bishe.platform.model.Quote;
import com.bishe.platform.model.QuoteRule;
import com.bishe.platform.model.Refund;
import com.bishe.platform.model.SchoolRequirement;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.ServicePackage;
import com.bishe.platform.model.StylePreset;
import com.bishe.platform.model.TrafficEvent;
import com.bishe.platform.service.AccessControlService;
import com.bishe.platform.service.AuditService;
import com.bishe.platform.service.CommerceCatalogService;
import com.bishe.platform.service.ContentService;
import com.bishe.platform.service.DataBackupService;
import com.bishe.platform.service.DataIntegrityService;
import com.bishe.platform.service.JsonToMysqlMigrationService;
import com.bishe.platform.service.LeadService;
import com.bishe.platform.service.OperationsService;
import com.bishe.platform.service.OrderService;
import com.bishe.platform.service.PaymentService;
import com.bishe.platform.service.QuoteRuleService;
import com.bishe.platform.service.QuoteService;
import com.bishe.platform.service.StylePresetService;
import com.bishe.platform.service.TrafficEventService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AccessControlService accessControlService;
    private final ContentService contentService;
    private final QuoteRuleService quoteRuleService;
    private final StylePresetService stylePresetService;
    private final CommerceCatalogService commerceCatalogService;
    private final DataBackupService dataBackupService;
    private final DataIntegrityService dataIntegrityService;
    private final JsonToMysqlMigrationService jsonToMysqlMigrationService;
    private final TrafficEventService trafficEventService;
    private final LeadService leadService;
    private final QuoteService quoteService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final OperationsService operationsService;
    private final AuditService auditService;

    public AdminController(AccessControlService accessControlService, ContentService contentService, QuoteRuleService quoteRuleService, StylePresetService stylePresetService, CommerceCatalogService commerceCatalogService, DataBackupService dataBackupService, DataIntegrityService dataIntegrityService, JsonToMysqlMigrationService jsonToMysqlMigrationService, TrafficEventService trafficEventService, LeadService leadService, QuoteService quoteService, OrderService orderService, PaymentService paymentService, OperationsService operationsService, AuditService auditService) {
        this.accessControlService = accessControlService;
        this.contentService = contentService;
        this.quoteRuleService = quoteRuleService;
        this.stylePresetService = stylePresetService;
        this.commerceCatalogService = commerceCatalogService;
        this.dataBackupService = dataBackupService;
        this.dataIntegrityService = dataIntegrityService;
        this.jsonToMysqlMigrationService = jsonToMysqlMigrationService;
        this.trafficEventService = trafficEventService;
        this.leadService = leadService;
        this.quoteService = quoteService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.operationsService = operationsService;
        this.auditService = auditService;
    }

    @GetMapping("/session")
    public ApiResponse<Map<String, Object>> session(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        return ApiResponse.ok(accessControlService.session(token));
    }

    @GetMapping("/users")
    public ApiResponse<List<Map<String, Object>>> users(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "user:read");
        return ApiResponse.ok(accessControlService.userViews());
    }

    @GetMapping("/leads")
    public ApiResponse<List<Lead>> leads(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "lead:read");
        return ApiResponse.ok(leadService.list());
    }

    @PatchMapping("/leads/{id}/status")
    public ApiResponse<Lead> updateLeadStatus(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                              @PathVariable String id,
                                              @RequestParam LeadStatus status) {
        requirePermission(token, "lead:write");
        return ApiResponse.ok(leadService.updateStatus(id, status));
    }

    @PostMapping("/leads/{id}/logs")
    public ApiResponse<Lead> appendLog(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                       @PathVariable String id,
                                       @RequestBody Map<String, String> payload) {
        requirePermission(token, "lead:write");
        return ApiResponse.ok(leadService.appendLog(id, payload.getOrDefault("content", "")));
    }

    @PostMapping("/quotes")
    public ApiResponse<Quote> createQuote(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                          @Valid @RequestBody QuoteCreateRequest request) {
        requirePermission(token, "quote:write");
        return ApiResponse.ok(quoteService.create(request.getLeadId(), request.getPackageType()));
    }

    @GetMapping("/quotes")
    public ApiResponse<List<Quote>> quotes(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "quote:read");
        return ApiResponse.ok(quoteService.list());
    }

    @PostMapping("/orders")
    public ApiResponse<ServiceOrder> createOrder(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                 @Valid @RequestBody OrderCreateRequest request) {
        requirePermission(token, "order:write");
        return ApiResponse.ok(orderService.create(request.getLeadId(), request.getQuoteId()));
    }

    @GetMapping("/orders")
    public ApiResponse<List<ServiceOrder>> orders(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "order:read");
        return ApiResponse.ok(orderService.list());
    }

    @PatchMapping("/orders/{id}/status")
    public ApiResponse<ServiceOrder> updateOrderStatus(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                       @PathVariable String id,
                                                       @RequestParam OrderStatus status) {
        requirePermission(token, "order:write");
        return ApiResponse.ok(orderService.updateStatus(id, status));
    }

    @PostMapping("/payments")
    public ApiResponse<Payment> createPayment(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                              @Valid @RequestBody PaymentCreateRequest request) {
        requirePermission(token, "payment:write");
        // 管理员创建支付单前也需要校验订单存在性
        orderService.get(request.getOrderId());
        Payment payment = new Payment();
        payment.setOrderId(request.getOrderId());
        payment.setPaymentType(request.getPaymentType());
        payment.setChannel(request.getChannel());
        payment.setClientRequestId(request.getClientRequestId());
        payment.setAmount(request.getAmount());
        return ApiResponse.ok(paymentService.create(payment));
    }

    @PostMapping("/payments/{id}/simulate-paid")
    public ApiResponse<Payment> simulatePaid(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                             @PathVariable String id) {
        requirePermission(token, "payment:write");
        return ApiResponse.ok(paymentService.simulatePaid(id));
    }

    @GetMapping("/payments")
    public ApiResponse<List<Payment>> payments(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "payment:read");
        return ApiResponse.ok(paymentService.list());
    }

    @GetMapping("/deliverables")
    public ApiResponse<List<DeliverableFile>> deliverables(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "deliverable:read");
        return ApiResponse.ok(operationsService.deliverables());
    }

    @PostMapping("/deliverables")
    public ApiResponse<DeliverableFile> addDeliverable(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                       @RequestBody Map<String, String> payload) {
        requirePermission(token, "deliverable:write");
        return ApiResponse.ok(operationsService.addDeliverable(
                payload.getOrDefault("orderId", ""),
                payload.getOrDefault("fileName", "项目资料.zip"),
                payload.getOrDefault("fileType", "delivery"),
                payload.getOrDefault("stage", "完整交付"),
                payload.getOrDefault("uploadedBy", "运营")
        ));
    }

    @GetMapping("/refunds")
    public ApiResponse<List<Refund>> refunds(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "refund:read");
        return ApiResponse.ok(operationsService.refunds());
    }

    @PostMapping("/refunds")
    public ApiResponse<Refund> requestRefund(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                             @RequestBody Map<String, String> payload) {
        requirePermission(token, "refund:write");
        return ApiResponse.ok(operationsService.requestRefund(
                payload.getOrDefault("paymentId", ""),
                payload.getOrDefault("orderId", ""),
                parseMoney(payload.get("requestAmount"), "退款金额"),
                payload.getOrDefault("reason", "用户申请退款")
        ));
    }

    @PostMapping("/refunds/{id}/review")
    public ApiResponse<Refund> reviewRefund(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                            @PathVariable String id,
                                            @RequestBody Map<String, String> payload) {
        requirePermission(token, "refund:write");
        return ApiResponse.ok(operationsService.reviewRefund(
                id,
                parseMoney(payload.get("approvedAmount"), "审批退款金额"),
                payload.getOrDefault("reviewedBy", "财务"),
                Boolean.parseBoolean(payload.getOrDefault("approved", "true"))
        ));
    }

    @GetMapping("/templates")
    public ApiResponse<List<ProjectTemplate>> templates(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "template:read");
        return ApiResponse.ok(operationsService.templates());
    }

    @GetMapping("/content")
    public ApiResponse<List<ContentBlock>> content(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "content:read");
        return ApiResponse.ok(contentService.blocks());
    }

    @PostMapping("/content")
    public ApiResponse<ContentBlock> upsertContent(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                   @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "content:write");
        return ApiResponse.ok(contentService.upsert(payload, user.getName()));
    }

    @GetMapping("/quote-rules")
    public ApiResponse<List<QuoteRule>> quoteRules(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "quote-rule:read");
        return ApiResponse.ok(quoteRuleService.rules());
    }

    @PostMapping("/quote-rules")
    public ApiResponse<QuoteRule> upsertQuoteRule(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                  @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "quote-rule:write");
        return ApiResponse.ok(quoteRuleService.upsert(payload, user.getName()));
    }

    @GetMapping("/style-presets")
    public ApiResponse<List<StylePreset>> stylePresets(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "style:read");
        return ApiResponse.ok(stylePresetService.presets());
    }

    @PostMapping("/style-presets")
    public ApiResponse<StylePreset> upsertStylePreset(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                      @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "style:write");
        return ApiResponse.ok(stylePresetService.upsert(payload, user.getName()));
    }

    @GetMapping("/packages")
    public ApiResponse<List<ServicePackage>> packages(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "catalog:read");
        return ApiResponse.ok(commerceCatalogService.packages());
    }

    @PostMapping("/packages")
    public ApiResponse<ServicePackage> upsertPackage(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                     @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "catalog:write");
        return ApiResponse.ok(commerceCatalogService.upsertPackage(payload, user.getName()));
    }

    @GetMapping("/school-requirements")
    public ApiResponse<List<SchoolRequirement>> schoolRequirements(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "catalog:read");
        return ApiResponse.ok(commerceCatalogService.schoolRequirements());
    }

    @PostMapping("/school-requirements")
    public ApiResponse<SchoolRequirement> upsertSchoolRequirement(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                                  @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "catalog:write");
        return ApiResponse.ok(commerceCatalogService.upsertRequirement(payload, user.getName()));
    }

    @GetMapping("/backups")
    public ApiResponse<List<BackupSnapshot>> backups(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "backup:read");
        return ApiResponse.ok(dataBackupService.snapshots());
    }

    @PostMapping("/backups")
    public ApiResponse<BackupSnapshot> createBackup(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                    @RequestBody Map<String, String> payload) {
        AdminUser user = requirePermission(token, "backup:write");
        return ApiResponse.ok(dataBackupService.create(user.getName(), payload.getOrDefault("note", "手动运营快照")));
    }

    @PostMapping("/backups/{id}/verify")
    public ApiResponse<Map<String, Object>> verifyBackup(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                         @PathVariable String id) {
        requirePermission(token, "backup:read");
        return ApiResponse.ok(dataBackupService.verify(id));
    }

    @GetMapping("/analytics")
    public ApiResponse<Map<String, Object>> analytics(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "analytics:read");
        return ApiResponse.ok(operationsService.analytics());
    }

    @GetMapping("/system-health")
    public ApiResponse<Map<String, Object>> systemHealth(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "analytics:read");
        return ApiResponse.ok(dataIntegrityService.inspect());
    }

    @GetMapping("/system/json-to-mysql")
    public ApiResponse<Map<String, Object>> jsonToMysqlPreview(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "backup:read");
        return ApiResponse.ok(jsonToMysqlMigrationService.preview());
    }

    @PostMapping("/system/json-to-mysql/import")
    public ApiResponse<Map<String, Object>> importJsonToMysql(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                              @RequestParam(value = "dryRun", defaultValue = "true") boolean dryRun) {
        AdminUser user = requirePermission(token, "backup:write");
        return ApiResponse.ok(jsonToMysqlMigrationService.importAll(user.getName(), dryRun));
    }

    @GetMapping("/traffic")
    public ApiResponse<Map<String, Object>> trafficAnalytics(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "analytics:read");
        return ApiResponse.ok(trafficEventService.analytics());
    }

    @GetMapping("/traffic/events")
    public ApiResponse<List<TrafficEvent>> trafficEvents(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "analytics:read");
        return ApiResponse.ok(trafficEventService.events());
    }

    @GetMapping("/tickets")
    public ApiResponse<List<AfterSalesTicket>> tickets(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "ticket:read");
        return ApiResponse.ok(operationsService.tickets());
    }

    @PostMapping("/tickets/{id}/handle")
    public ApiResponse<AfterSalesTicket> handleTicket(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                      @PathVariable String id,
                                                      @RequestBody Map<String, String> payload) {
        requirePermission(token, "ticket:write");
        return ApiResponse.ok(operationsService.handleTicket(
                id,
                payload.getOrDefault("status", "IN_PROGRESS"),
                payload.getOrDefault("handler", "客服"),
                payload.getOrDefault("resolution", "已记录，等待进一步处理")
        ));
    }

    @GetMapping("/logs")
    public ApiResponse<List<OperationLog>> logs(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "audit:read");
        return ApiResponse.ok(auditService.logs());
    }

    @GetMapping("/notifications")
    public ApiResponse<List<NotificationItem>> notifications(@RequestHeader(value = "X-Admin-Token", required = false) String token) {
        requirePermission(token, "notification:read");
        return ApiResponse.ok(auditService.notifications());
    }

    @PostMapping("/notifications/{id}/read")
    public ApiResponse<NotificationItem> markNotificationRead(@RequestHeader(value = "X-Admin-Token", required = false) String token,
                                                              @PathVariable String id) {
        requirePermission(token, "notification:write");
        return ApiResponse.ok(auditService.markRead(id));
    }

    private AdminUser requirePermission(String token, String permission) {
        return accessControlService.require(token, permission);
    }

    private BigDecimal parseMoney(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + "不能为空");
        }
        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(fieldName + "格式错误");
        }
    }
}
