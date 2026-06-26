package com.bishe.platform;

import com.bishe.platform.common.ForbiddenException;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.service.AccessControlService;
import com.bishe.platform.service.PlatformStore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AccessControlServiceTest {
    @Test
    void requireTreatsNullPermissionListAsNoPermissions() {
        PlatformStore store = mock(PlatformStore.class);
        AdminUser user = new AdminUser();
        user.setId("USR-1");
        user.setStatus("ACTIVE");
        user.setPermissions(null);
        when(store.readAdminUserByTokenHash(anyString())).thenReturn(user);

        AccessControlService service = new AccessControlService(new AppProperties(), store);

        assertThrows(ForbiddenException.class, () -> service.require("valid-token", "lead:read"));
    }
}
