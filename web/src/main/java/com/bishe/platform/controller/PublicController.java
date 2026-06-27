package com.bishe.platform.controller;

import com.bishe.platform.common.ApiResponse;
import com.bishe.platform.dto.LeadCreateRequest;
import com.bishe.platform.dto.LeadPublicResponse;
import com.bishe.platform.dto.PaymentCreateRequest;
import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.ContentBlock;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.SchoolRequirement;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.ServicePackage;
import com.bishe.platform.model.StudentAccount;
import com.bishe.platform.model.StylePreset;
import com.bishe.platform.model.TrafficEvent;
import com.bishe.platform.service.CommerceCatalogService;
import com.bishe.platform.service.DistributedLockService;
import com.bishe.platform.service.IdempotencyService;
import com.bishe.platform.service.PlatformStore;
import com.bishe.platform.service.PrivacySanitizer;
import com.bishe.platform.service.StylePresetService;
import com.bishe.platform.service.LeadService;
import com.bishe.platform.service.ContentService;
import com.bishe.platform.service.OperationsService;
import com.bishe.platform.service.OrderService;
import com.bishe.platform.service.PaymentService;
import com.bishe.platform.service.StudentAccountService;
import com.bishe.platform.service.VerificationCodeService;
import com.bishe.platform.service.TrafficEventService;
import com.bishe.platform.service.RateLimitDecisionService;
import com.bishe.platform.config.AppProperties;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
public class PublicController {
    private static final Logger log = LoggerFactory.getLogger(PublicController.class);

    private final LeadService leadService;
    private final ContentService contentService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final OperationsService operationsService;
    private final StylePresetService stylePresetService;
    private final StudentAccountService studentAccountService;
    private final VerificationCodeService verificationCodeService;
    private final CommerceCatalogService commerceCatalogService;
    private final TrafficEventService trafficEventService;
    private final PlatformStore store;
    private final DistributedLockService lockService;
    private final AppProperties properties;
    private final RateLimitDecisionService rateLimitDecisionService;
    private final IdempotencyService idempotencyService;

    public PublicController(LeadService leadService, ContentService contentService, OrderService orderService,
                           PaymentService paymentService, OperationsService operationsService,
                           StylePresetService stylePresetService, StudentAccountService studentAccountService,
                           VerificationCodeService verificationCodeService, CommerceCatalogService commerceCatalogService,
                           TrafficEventService trafficEventService, PlatformStore store,
                           DistributedLockService lockService, AppProperties properties,
                           RateLimitDecisionService rateLimitDecisionService, IdempotencyService idempotencyService) {
        this.leadService = leadService;
        this.contentService = contentService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.operationsService = operationsService;
        this.stylePresetService = stylePresetService;
        this.studentAccountService = studentAccountService;
        this.verificationCodeService = verificationCodeService;
        this.commerceCatalogService = commerceCatalogService;
        this.trafficEventService = trafficEventService;
        this.store = store;
        this.lockService = lockService;
        this.properties = properties;
        this.rateLimitDecisionService = rateLimitDecisionService;
        this.idempotencyService = idempotencyService;
    }

    @GetMapping("/options")
    public ApiResponse<Map<String, Object>> options() {
        return ApiResponse.ok(leadService.options());
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, String> dependencies = new java.util.LinkedHashMap<>();
        boolean allHealthy = true;

        // 检查数据库连接
        try {
            store.readLeads().size(); // 执行简单查询验证连接
            dependencies.put("database", "UP");
        } catch (Exception e) {
            log.warn("health dependency check failed: database type={}", e.getClass().getSimpleName());
            dependencies.put("database", "DOWN");
            allHealthy = false;
        }

        // 检查Redis（如果启用）
        if (properties.getRedis().isEnabled()) {
            try {
                lockService.withLock("health:check", () -> "ok");
                dependencies.put("redis", "UP");
            } catch (Exception e) {
                log.warn("health dependency check failed: redis type={}", e.getClass().getSimpleName());
                dependencies.put("redis", "DOWN");
                allHealthy = false;
            }
        }

        return ApiResponse.ok(Map.of(
                "status", allHealthy ? "UP" : "DEGRADED",
                "service", "bishe-platform-web",
                "dependencies", dependencies,
                "checkedAt", LocalDateTime.now()
        ));
    }

    @GetMapping("/content")
    public ApiResponse<List<ContentBlock>> content() {
        return ApiResponse.ok(contentService.publicBlocks());
    }

    @GetMapping("/style-presets")
    public ApiResponse<List<StylePreset>> stylePresets() {
        return ApiResponse.ok(stylePresetService.publicPresets());
    }

    @GetMapping("/packages")
    public ApiResponse<List<ServicePackage>> packages() {
        return ApiResponse.ok(commerceCatalogService.publicPackages());
    }

    @GetMapping("/school-requirements")
    public ApiResponse<List<SchoolRequirement>> schoolRequirements() {
        return ApiResponse.ok(commerceCatalogService.publicRequirements());
    }

    @PostMapping("/events")
    public ApiResponse<TrafficEvent> recordEvent(@RequestBody Map<String, String> payload) {
        return ApiResponse.ok(trafficEventService.record(payload));
    }

    @PostMapping("/leads")
    public ApiResponse<LeadPublicResponse> createLead(@Valid @RequestBody LeadCreateRequest request,
                                                       @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey) {
        // 真正的幂等性保护：持久化幂等记录
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            Lead lead = idempotencyService.executeIdempotent(
                "lead",
                idempotencyKey.trim(),
                request,
                req -> {
                    Lead created = leadService.create(req);
                     return new IdempotencyService.IdempotentResult<>(
                         "Lead",
                         created.getId(),
                         created
                     );
                 },
                 leadId -> leadService.getById(leadId)
             );
            return ApiResponse.ok(LeadPublicResponse.from(lead));
        }
        Lead lead = leadService.create(request);
        return ApiResponse.ok(LeadPublicResponse.from(lead));
    }

    @PostMapping("/accounts/send-code")
    public ApiResponse<Map<String, Object>> sendVerificationCode(@RequestBody Map<String, String> payload,
                                                                  jakarta.servlet.http.HttpServletRequest request) {
        String contact = payload.getOrDefault("contact", "").trim();
        if (contact.isBlank()) {
            throw new IllegalArgumentException("请填写联系方式");
        }

        // 联系方式格式校验
        if (!isValidContact(contact)) {
            throw new IllegalArgumentException("联系方式格式无效");
        }

        // 限流检查：按联系方式和IP双重限流
        String clientIp = getClientIp(request);
        rateLimitDecisionService.checkSendCodeRateLimit(contact, clientIp);

        verificationCodeService.sendCode(contact);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sent", true);
        String debugCode = verificationCodeService.debugCode(contact);
        if (!debugCode.isBlank()) {
            result.put("debugCode", debugCode);
        }
        return ApiResponse.ok(result);
    }

    @PostMapping("/accounts/login")
    public ApiResponse<Map<String, Object>> accountLogin(@RequestBody Map<String, String> payload,
                                                         jakarta.servlet.http.HttpServletRequest request) {
        String contact = payload.getOrDefault("contact", "").trim();
        String displayName = payload.getOrDefault("displayName", "");
        String verificationCode = payload.get("verificationCode");

        if (verificationCode == null || verificationCode.isBlank()) {
            throw new IllegalArgumentException("验证码不能为空");
        }

        // 限流检查：按联系方式和IP双重限流
        String clientIp = getClientIp(request);
        rateLimitDecisionService.checkLoginRateLimit(contact, clientIp);

        StudentAccount account = studentAccountService.login(contact, displayName, verificationCode);
        return ApiResponse.ok(studentAccountService.portalForLogin(account.getToken()));
    }

    @GetMapping("/accounts/me")
    public ApiResponse<Map<String, Object>> accountPortalByHeader(
            @RequestHeader(value = "X-Student-Token", required = true) String headerToken) {
        if (headerToken == null || headerToken.isBlank()) {
            throw new com.bishe.platform.common.UnauthorizedException("缺少认证令牌，请在Header中传递X-Student-Token");
        }
        return ApiResponse.ok(studentAccountService.portal(headerToken));
    }

    @GetMapping("/orders/{number}")
    public ApiResponse<ServiceOrder> getOrder(@PathVariable String number,
                                              @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                              @RequestParam(value = "token", required = false) String queryToken) {
        ServiceOrder order = orderService.getByPublicNumber(number);
        studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);
        order.setCustomerContact(PrivacySanitizer.maskContact(order.getCustomerContact()));
        return ApiResponse.ok(order);
    }

    @PostMapping("/payments")
    public ApiResponse<Payment> createPayment(@Valid @RequestBody PaymentCreateRequest request,
                                              @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                              @RequestParam(value = "token", required = false) String queryToken) {
        // 归属校验：确认学生有权为该订单创建支付单
        ServiceOrder order = orderService.getByPublicNumber(request.getOrderId());
        studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);

        Payment payment = new Payment();
        payment.setOrderId(order.getId());
        payment.setPaymentType(request.getPaymentType());
        payment.setChannel(request.getChannel());
        payment.setClientRequestId(request.getClientRequestId());
        payment.setAmount(request.getAmount());
        return ApiResponse.ok(paymentService.create(payment));
    }

    @PostMapping("/payments/callback")
    public ApiResponse<Payment> paymentCallback(@RequestBody Map<String, String> payload) {
        return ApiResponse.ok(paymentService.handleCallback(payload));
    }

    @GetMapping("/orders/{number}/files")
    public ApiResponse<List<DeliverableFile>> orderFiles(@PathVariable String number,
                                                         @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                                         @RequestParam(value = "token", required = false) String queryToken) {
        ServiceOrder order = orderService.getByPublicNumber(number);
        studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);
        return ApiResponse.ok(operationsService.deliverables().stream()
                .filter(file -> file.getOrderId().equals(order.getId()))
                .toList());
    }

    @PostMapping("/orders/{number}/files")
    public ApiResponse<DeliverableFile> uploadOrderFile(@PathVariable String number,
                                                        @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                                        @RequestParam(value = "token", required = false) String queryToken,
                                                        @RequestBody Map<String, String> payload) {
        ServiceOrder order = orderService.getByPublicNumber(number);
        var account = studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);
        return ApiResponse.ok(operationsService.addDeliverable(
                order.getId(),
                payload.getOrDefault("fileName", "学校要求.pdf"),
                payload.getOrDefault("fileType", "requirement"),
                payload.getOrDefault("stage", "用户资料"),
                account.getDisplayName() == null || account.getDisplayName().isBlank() ? "学生" : account.getDisplayName()
        ));
    }

    @GetMapping("/orders/{number}/tickets")
    public ApiResponse<List<AfterSalesTicket>> orderTickets(@PathVariable String number,
                                                            @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                                            @RequestParam(value = "token", required = false) String queryToken) {
        ServiceOrder order = orderService.getByPublicNumber(number);
        studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);
        return ApiResponse.ok(operationsService.tickets().stream()
                .filter(ticket -> ticket.getOrderId().equals(order.getId()))
                .toList());
    }

    @PostMapping("/orders/{number}/tickets")
    public ApiResponse<AfterSalesTicket> createTicket(@PathVariable String number,
                                                      @RequestHeader(value = "X-Student-Token", required = false) String headerToken,
                                                      @RequestParam(value = "token", required = false) String queryToken,
                                                      @RequestBody Map<String, String> payload) {
        ServiceOrder order = orderService.getByPublicNumber(number);
        studentAccountService.requireOrderAccess(studentToken(headerToken, queryToken), order);
        return ApiResponse.ok(operationsService.createTicket(
                order.getId(),
                payload.getOrDefault("category", "运行问题"),
                payload.getOrDefault("title", "售后支持请求"),
                payload.getOrDefault("content", "需要协助确认运行环境或演示流程"),
                payload.getOrDefault("priority", "NORMAL")
        ));
    }

    private String studentToken(String headerToken, String queryToken) {
        // 安全策略：禁止通过QueryString传递token（会泄露到日志/历史记录）
        if (queryToken != null && !queryToken.isBlank()) {
            log.warn("检测到不安全的token传递方式(Query参数) - 已拒绝");
            throw new com.bishe.platform.common.UnauthorizedException("禁止通过Query参数传递token，请使用X-Student-Token Header");
        }
        if (headerToken == null || headerToken.isBlank()) {
            throw new com.bishe.platform.common.UnauthorizedException("缺少认证令牌，请在Header中传递X-Student-Token");
        }
        return headerToken;
    }

    private boolean isValidContact(String contact) {
        // 简单的手机号/邮箱格式检查
        if (contact.matches("^1[3-9]\\d{9}$")) {
            return true; // 中国大陆手机号
        }
        if (contact.matches("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$")) {
            return true; // 邮箱格式
        }
        return false;
    }

    private String getClientIp(jakarta.servlet.http.HttpServletRequest request) {
        if (properties.isTrustProxyHeaders()) {
            String forwardedFor = request.getHeader("X-Forwarded-For");
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                return cleanClientIp(forwardedFor.split(",")[0]);
            }
            String realIp = request.getHeader("X-Real-IP");
            if (realIp != null && !realIp.isBlank()) {
                return cleanClientIp(realIp);
            }
        }
        return cleanClientIp(request.getRemoteAddr());
    }

    private String cleanClientIp(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String cleaned = value.trim();
        return cleaned.length() > 64 ? cleaned.substring(0, 64) : cleaned;
    }
}
