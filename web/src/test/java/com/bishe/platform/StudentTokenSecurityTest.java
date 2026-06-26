package com.bishe.platform;

import com.bishe.platform.common.UnauthorizedException;
import com.bishe.platform.controller.PublicController;
import com.bishe.platform.dto.PaymentCreateRequest;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.service.*;
import com.bishe.platform.config.AppProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * 学生token安全测试 - 验证P1-2修复
 * 确保token只能通过Header传递，不能通过URL/Query参数
 */
class StudentTokenSecurityTest {

    private PublicController controller;
    private StudentAccountService studentAccountService;
    private OrderService orderService;
    private PaymentService paymentService;
    private PlatformStore store;
    private AppProperties properties;

    @BeforeEach
    void setUp() {
        // Mock所有依赖
        LeadService leadService = mock(LeadService.class);
        ContentService contentService = mock(ContentService.class);
        orderService = mock(OrderService.class);
        paymentService = mock(PaymentService.class);
        OperationsService operationsService = mock(OperationsService.class);
        StylePresetService stylePresetService = mock(StylePresetService.class);
        studentAccountService = mock(StudentAccountService.class);
        VerificationCodeService verificationCodeService = mock(VerificationCodeService.class);
        CommerceCatalogService commerceCatalogService = mock(CommerceCatalogService.class);
        TrafficEventService trafficEventService = mock(TrafficEventService.class);
        store = mock(PlatformStore.class);
        DistributedLockService lockService = mock(DistributedLockService.class);
        properties = new AppProperties();
        RateLimitDecisionService rateLimitDecisionService = mock(RateLimitDecisionService.class);
        IdempotencyService idempotencyService = mock(IdempotencyService.class);

        controller = new PublicController(
            leadService, contentService, orderService, paymentService, operationsService,
            stylePresetService, studentAccountService, verificationCodeService,
            commerceCatalogService, trafficEventService, store, lockService, properties,
            rateLimitDecisionService, idempotencyService
        );
    }

    @Test
    void testAccountMeRequiresHeaderToken() {
        // 准备mock返回
        when(studentAccountService.portal("valid-token"))
            .thenReturn(Map.of("contact", "138****8000"));

        // 通过Header传递token - 应该成功
        var response = controller.accountPortalByHeader("valid-token");
        assertNotNull(response);
        assertEquals("138****8000", response.getData().get("contact"));

        // 验证调用
        verify(studentAccountService, times(1)).portal("valid-token");
    }

    @Test
    void testAccountMeRejectsEmptyHeaderToken() {
        // 空token应该抛异常
        assertThrows(UnauthorizedException.class, () -> {
            controller.accountPortalByHeader("");
        });

        assertThrows(UnauthorizedException.class, () -> {
            controller.accountPortalByHeader("   ");
        });
    }

    @Test
    void testAccountMeRejectsNullHeaderToken() {
        // null token应该抛异常
        assertThrows(UnauthorizedException.class, () -> {
            controller.accountPortalByHeader(null);
        });
    }

    @Test
    void testProtectedOrderRejectsQueryTokenEvenWhenHeaderExists() {
        ServiceOrder order = new ServiceOrder();
        order.setId("ORD-1");
        when(orderService.getByPublicNumber("NO-1")).thenReturn(order);

        assertThrows(UnauthorizedException.class,
                () -> controller.getOrder("NO-1", "header-token", "query-token"));
        verify(studentAccountService, never()).requireOrderAccess(anyString(), any());
    }

    @Test
    void createPaymentUsesInternalOrderIdAfterPublicNumberAccessCheck() {
        ServiceOrder order = new ServiceOrder();
        order.setId("ORDER-1");
        order.setLeadId("LEAD-1");
        when(orderService.getByPublicNumber("LEAD-1")).thenReturn(order);

        Payment created = new Payment();
        created.setId("PAY-1");
        when(paymentService.create(any())).thenReturn(created);

        PaymentCreateRequest request = new PaymentCreateRequest();
        request.setOrderId("LEAD-1");
        request.setPaymentType("deposit");
        request.setChannel("WECHAT");
        request.setClientRequestId("REQ-1");
        request.setAmount(new BigDecimal("100.00"));

        var response = controller.createPayment(request, "header-token", null);

        assertEquals("PAY-1", response.getData().getId());
        verify(studentAccountService).requireOrderAccess("header-token", order);
        verify(paymentService).create(argThat(payment -> "ORDER-1".equals(payment.getOrderId())));
    }

    @Test
    void healthDoesNotExposeDependencyExceptionDetails() {
        when(store.readLeads()).thenThrow(new IllegalStateException("jdbc:mysql://secret-host/db password=secret"));

        var response = controller.health();

        String rendered = response.getData().toString();
        assertTrue(rendered.contains("DEGRADED"));
        assertTrue(rendered.contains("database=DOWN"));
        assertFalse(rendered.contains("secret-host"));
        assertFalse(rendered.contains("password=secret"));
    }
}
