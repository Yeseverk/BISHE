package com.bishe.platform;

import com.bishe.platform.model.StudentAccount;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.service.AuditService;
import com.bishe.platform.service.PlatformStore;
import com.bishe.platform.service.StudentAccountService;
import com.bishe.platform.service.VerificationCodeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class StudentAccountServiceTest {
    private PlatformStore store;
    private StudentAccountService service;

    @BeforeEach
    void setUp() {
        store = mock(PlatformStore.class);
        service = new StudentAccountService(store, mock(AuditService.class), mock(VerificationCodeService.class));
        when(store.readLeads()).thenReturn(List.of());
        when(store.readOrders()).thenReturn(List.of());
        when(store.readPayments()).thenReturn(List.of());
        when(store.readDeliverables()).thenReturn(List.of());
        when(store.readTickets()).thenReturn(List.of());
    }

    @Test
    void portalDoesNotEchoSessionToken() {
        when(store.readStudentAccounts()).thenReturn(List.of(account()));

        Map<String, Object> portal = service.portal("raw-token");
        StudentAccount account = (StudentAccount) portal.get("account");

        assertNull(account.getToken());
        assertEquals("138****8000", account.getContact());
    }

    @Test
    void portalForLoginIncludesSessionTokenOnce() {
        when(store.readStudentAccounts()).thenReturn(List.of(account()));

        Map<String, Object> portal = service.portalForLogin("raw-token");
        StudentAccount account = (StudentAccount) portal.get("account");

        assertEquals("raw-token", account.getToken());
        assertEquals("138****8000", account.getContact());
    }

    @Test
    @SuppressWarnings("unchecked")
    void portalMasksLeadAndOrderContacts() {
        Lead lead = new Lead();
        lead.setId("LEAD-1");
        lead.setContact("13800138000");
        lead.setInternalWorkOrder("internal plan");
        lead.setCommunicationLogs(List.of("operator note"));
        lead.setRiskTags(List.of("internal-risk"));
        ServiceOrder order = new ServiceOrder();
        order.setId("ORDER-1");
        order.setLeadId("LEAD-1");
        order.setCustomerContact("13800138000");

        when(store.readStudentAccounts()).thenReturn(List.of(account()));
        when(store.readLeads()).thenReturn(List.of(lead));
        when(store.readOrders()).thenReturn(List.of(order));

        Map<String, Object> portal = service.portal("raw-token");
        Lead leadView = ((List<Lead>) portal.get("leads")).get(0);
        ServiceOrder orderView = ((List<ServiceOrder>) portal.get("orders")).get(0);

        assertEquals("138****8000", leadView.getContact());
        assertNull(leadView.getInternalWorkOrder());
        assertTrue(leadView.getCommunicationLogs().isEmpty());
        assertTrue(leadView.getRiskTags().isEmpty());
        assertEquals("138****8000", orderView.getCustomerContact());
    }

    @Test
    @SuppressWarnings("unchecked")
    void portalDoesNotExposePaymentCallbackPayload() {
        ServiceOrder order = new ServiceOrder();
        order.setId("ORDER-1");
        order.setCustomerContact("13800138000");
        Payment payment = new Payment();
        payment.setId("PAY-1");
        payment.setOrderId("ORDER-1");
        payment.setCallbackPayload("{signature=***, raw=payload}");

        when(store.readStudentAccounts()).thenReturn(List.of(account()));
        when(store.readOrders()).thenReturn(List.of(order));
        when(store.readPayments()).thenReturn(List.of(payment));

        Map<String, Object> portal = service.portal("raw-token");
        Payment paymentView = ((List<Payment>) portal.get("payments")).get(0);

        assertNull(paymentView.getCallbackPayload());
    }

    private StudentAccount account() {
        StudentAccount account = new StudentAccount();
        account.setId("STU-1");
        account.setContact("13800138000");
        account.setDisplayName("学生");
        account.setToken("raw-token");
        account.setStatus("ACTIVE");
        return account;
    }
}
