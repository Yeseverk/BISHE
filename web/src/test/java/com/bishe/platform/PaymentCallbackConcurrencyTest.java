package com.bishe.platform;

import com.bishe.platform.common.BadRequestException;
import com.bishe.platform.common.OptimisticLockException;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.PaymentStatus;
import com.bishe.platform.service.AuditService;
import com.bishe.platform.service.DistributedLockService;
import com.bishe.platform.service.OrderService;
import com.bishe.platform.service.PaymentService;
import com.bishe.platform.service.PlatformStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class PaymentCallbackConcurrencyTest {
    private static final String SECRET = "test-payment-secret-32chars-long-ok";

    private PlatformStore store;
    private OrderService orderService;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        store = mock(PlatformStore.class);
        orderService = mock(OrderService.class);
        AuditService auditService = mock(AuditService.class);
        DistributedLockService lockService = mock(DistributedLockService.class);
        AppProperties properties = new AppProperties();
        properties.setPaymentCallbackSecret(SECRET);

        when(lockService.withLock(anyString(), any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        when(store.inTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });

        paymentService = new PaymentService(store, orderService, auditService, properties, lockService);
    }

    @Test
    void optimisticLockConflictReturnsPaidPaymentWithoutUpdatingOrderAgain() {
        Payment pending = payment("PAY-123", PaymentStatus.PENDING, "TXN-123", 1L);
        Payment paid = payment("PAY-123", PaymentStatus.PAID, "TXN-123", 2L);
        when(store.readPayments())
                .thenReturn(List.of(pending))
                .thenReturn(List.of(pending))
                .thenReturn(List.of(paid));
        doThrow(new OptimisticLockException("Payment", "PAY-123", 1L))
                .when(store).updatePaymentStatus(eq("PAY-123"), eq(1L), eq(PaymentStatus.PAID), eq("TXN-123"), any());

        Payment result = paymentService.handleCallback(payload("PAY-123", "TXN-123", "1000.00"));

        assertEquals(PaymentStatus.PAID, result.getStatus());
        assertEquals("TXN-123", result.getTransactionNo());
        verify(orderService, never()).updatePayment(anyString(), any());
        verify(store, never()).writePaymentCallback(anyString(), anyString(), any(), anyString(), anyString(), any());
    }

    @Test
    void duplicatePaidCallbackReturnsSuccessWithoutUpdatingOrderAgain() {
        Payment paid = payment("PAY-456", PaymentStatus.PAID, "TXN-456", 2L);
        when(store.readPayments()).thenReturn(List.of(paid)).thenReturn(List.of(paid));

        Payment result = paymentService.handleCallback(payload("PAY-456", "TXN-456", "1000.00"));

        assertEquals(PaymentStatus.PAID, result.getStatus());
        verify(orderService, never()).updatePayment(anyString(), any());
        verify(store, never()).updatePaymentStatus(anyString(), anyLong(), any(), anyString(), any());
    }

    @Test
    void conflictWithDifferentTransactionNumberIsRejected() {
        Payment pending = payment("PAY-789", PaymentStatus.PENDING, "TXN-NEW", 1L);
        Payment paid = payment("PAY-789", PaymentStatus.PAID, "TXN-OLD", 2L);
        when(store.readPayments())
                .thenReturn(List.of(pending))
                .thenReturn(List.of(pending))
                .thenReturn(List.of(paid));
        doThrow(new OptimisticLockException("Payment", "PAY-789", 1L))
                .when(store).updatePaymentStatus(eq("PAY-789"), eq(1L), eq(PaymentStatus.PAID), eq("TXN-NEW"), any());

        assertThrows(BadRequestException.class,
                () -> paymentService.handleCallback(payload("PAY-789", "TXN-NEW", "1000.00")));
        verify(orderService, never()).updatePayment(anyString(), any());
    }

    @Test
    void missingCallbackSecretIsRejectedAsBadRequest() {
        PaymentService serviceWithoutSecret = new PaymentService(
                store,
                orderService,
                mock(AuditService.class),
                new AppProperties(),
                mockPassthroughLockService()
        );

        assertThrows(BadRequestException.class,
                () -> serviceWithoutSecret.handleCallback(Map.of(
                        "paymentId", "PAY-EMPTY-SECRET",
                        "transactionNo", "TXN-EMPTY-SECRET",
                        "amount", "1000.00",
                        "signature", "anything"
                )));
    }

    private Payment payment(String id, PaymentStatus status, String transactionNo, long version) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setOrderId("ORD-" + id);
        payment.setStatus(status);
        payment.setTransactionNo(transactionNo);
        payment.setAmount(new BigDecimal("1000.00"));
        payment.setVersion(version);
        return payment;
    }

    private Map<String, String> payload(String paymentId, String transactionNo, String amount) {
        return Map.of(
                "paymentId", paymentId,
                "transactionNo", transactionNo,
                "amount", amount,
                "signature", hmac(paymentId + transactionNo + amount)
        );
    }

    private DistributedLockService mockPassthroughLockService() {
        DistributedLockService lockService = mock(DistributedLockService.class);
        when(lockService.withLock(anyString(), any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        return lockService;
    }

    private String hmac(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            StringBuilder hex = new StringBuilder();
            for (byte value : mac.doFinal(data.getBytes(StandardCharsets.UTF_8))) {
                String part = Integer.toHexString(0xff & value);
                if (part.length() == 1) {
                    hex.append('0');
                }
                hex.append(part);
            }
            return hex.toString();
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
