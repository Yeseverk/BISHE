package com.bishe.platform;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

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
        when(store.readStudentAccountByTokenHash(hashToken("raw-token"))).thenReturn(account());

        Map<String, Object> portal = service.portal("raw-token");
        StudentAccount account = (StudentAccount) portal.get("account");

        assertNull(account.getToken());
        assertEquals("138****8000", account.getContact());
    }

    @Test
    void portalForLoginIncludesSessionTokenOnce() {
        when(store.readStudentAccountByTokenHash(hashToken("raw-token"))).thenReturn(account());

        Map<String, Object> portal = service.portalForLogin("raw-token");
        StudentAccount account = (StudentAccount) portal.get("account");

        assertNull(account.getToken());
        assertEquals("raw-token", portal.get("sessionToken"));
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

        when(store.readStudentAccountByTokenHash(hashToken("raw-token"))).thenReturn(account());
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

        when(store.readStudentAccountByTokenHash(hashToken("raw-token"))).thenReturn(account());
        when(store.readOrders()).thenReturn(List.of(order));
        when(store.readPayments()).thenReturn(List.of(payment));

        Map<String, Object> portal = service.portal("raw-token");
        Payment paymentView = ((List<Payment>) portal.get("payments")).get(0);

        assertNull(paymentView.getCallbackPayload());
    }

    @Test
    void loginGeneratesHighEntropyUrlSafeTokenAndPersistsOnlyHash() throws Exception {
        when(store.readStudentAccounts()).thenReturn(new ArrayList<>());

        StudentAccount account = service.login("13800138000", "学生");

        assertNotNull(account.getToken());
        assertTrue(account.getToken().length() >= 43);
        assertTrue(account.getToken().matches("[A-Za-z0-9_-]+"));
        assertFalse(account.getToken().startsWith("STU-TOKEN"));
        assertEquals(hashToken(account.getToken()), account.getTokenHash());

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String json = mapper.writeValueAsString(account);
        assertFalse(json.contains("\"token\""));
        assertTrue(json.contains("\"tokenHash\""));
        assertTrue(json.contains(hashToken(account.getToken())));

        StudentAccount legacy = mapper.readValue("{\"token\":\"legacy-token\"}", StudentAccount.class);
        assertEquals("legacy-token", legacy.getToken());
    }

    @Test
    void portalResolvesTokenByHashWithoutScanningAllStudentAccounts() {
        String token = "raw-token";
        when(store.readStudentAccountByTokenHash(hashToken(token))).thenReturn(account());

        service.portal(token);

        verify(store).readStudentAccountByTokenHash(hashToken(token));
        verify(store, never()).readStudentAccounts();
    }

    @Test
    void legacyRawTokensAreMigratedThroughStoreWithoutServiceSideFullScan() {
        String legacyToken = "STU-TOKEN-OLD-12345678";
        when(store.migrateLegacyStudentToken(legacyToken, hashToken(legacyToken))).thenReturn(account());

        service.portal(legacyToken);

        verify(store).readStudentAccountByTokenHash(hashToken(legacyToken));
        verify(store).migrateLegacyStudentToken(legacyToken, hashToken(legacyToken));
        verify(store, never()).readStudentAccounts();
    }

    private StudentAccount account() {
        StudentAccount account = new StudentAccount();
        account.setId("STU-1");
        account.setContact("13800138000");
        account.setDisplayName("学生");
        account.setToken("raw-token");
        account.setTokenHash(hashToken("raw-token"));
        account.setStatus("ACTIVE");
        return account;
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
