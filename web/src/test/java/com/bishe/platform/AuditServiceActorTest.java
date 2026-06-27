package com.bishe.platform;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.model.OperationLog;
import com.bishe.platform.service.AuditService;
import com.bishe.platform.service.PlatformStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditServiceActorTest {
    @AfterEach
    void tearDown() {
        AuditContext.clear();
    }

    @Test
    void systemActorUsesCurrentAdminDisplayNameInAuditLog() {
        PlatformStore store = mock(PlatformStore.class);
        AdminUser admin = new AdminUser();
        admin.setId("USR-SUPER");
        admin.setName("超级管理员");
        when(store.readAdminUsers()).thenReturn(List.of(admin));
        when(store.readLogs()).thenReturn(new ArrayList<>());

        AuditContext.bind("USR-SUPER");

        new AuditService(store, new AppProperties())
                .log("system", "CREATE_PAYMENT", "payment", "PAY-1", "deposit / 100.00");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<OperationLog>> logsCaptor = ArgumentCaptor.forClass(List.class);
        verify(store).writeLogs(logsCaptor.capture());
        assertEquals("超级管理员", logsCaptor.getValue().get(0).getActor());
    }
}
