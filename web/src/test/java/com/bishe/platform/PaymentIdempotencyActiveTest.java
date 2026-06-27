package com.bishe.platform;

import com.bishe.platform.common.BadRequestException;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.service.AuditService;
import com.bishe.platform.service.DistributedLockService;
import com.bishe.platform.service.OrderService;
import com.bishe.platform.service.PaymentService;
import com.bishe.platform.service.PlatformStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentIdempotencyActiveTest {
    private PlatformStore store;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        store = mock(PlatformStore.class);
        OrderService orderService = mock(OrderService.class);
        DistributedLockService lockService = mock(DistributedLockService.class);
        AuditService auditService = mock(AuditService.class);

        ServiceOrder order = new ServiceOrder();
        order.setId("ORD-1");
        order.setUnpaidAmount(new BigDecimal("1000.00"));
        when(orderService.get("ORD-1")).thenReturn(order);
        when(lockService.withLock(anyString(), any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        when(store.inTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });

        paymentService = new PaymentService(store, orderService, auditService, new AppProperties(), lockService);
    }

    @Test
    void reusedClientRequestIdWithSamePayloadReturnsExistingPayment() {
        Payment existing = payment("WECHAT");
        existing.setId("PAY-OLD");
        when(store.readPayments()).thenReturn(List.of(existing));

        Payment result = paymentService.create(payment("WECHAT"));

        assertEquals("PAY-OLD", result.getId());
        verify(store, never()).writePayments(any());
    }

    @Test
    void reusedClientRequestIdWithDifferentChannelIsRejected() {
        Payment existing = payment("WECHAT");
        existing.setId("PAY-OLD");
        when(store.readPayments()).thenReturn(List.of(existing));

        Payment incoming = payment("ALIPAY");

        assertThrows(BadRequestException.class, () -> paymentService.create(incoming));
    }

    @Test
    void invalidChannelIsRejectedInsteadOfFallingBackToWechat() {
        Payment incoming = payment("UNKNOWN");

        assertThrows(BadRequestException.class, () -> paymentService.create(incoming));
        verify(store, never()).writePayments(any());
    }

    private Payment payment(String channel) {
        Payment payment = new Payment();
        payment.setOrderId("ORD-1");
        payment.setPaymentType("deposit");
        payment.setChannel(channel);
        payment.setClientRequestId("REQ-1");
        payment.setAmount(new BigDecimal("100.00"));
        return payment;
    }
}
