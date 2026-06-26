package com.bishe.platform;

import com.bishe.platform.common.BadRequestException;
import com.bishe.platform.dto.LeadCreateRequest;
import com.bishe.platform.model.Lead;
import com.bishe.platform.service.DistributedLockService;
import com.bishe.platform.service.IdempotencyService;
import com.bishe.platform.service.PlatformStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class LeadIdempotencyTest {

    private PlatformStore store;
    private IdempotencyService service;
    private AtomicReference<IdempotencyService.IdempotencyRecord> savedRecord;

    @BeforeEach
    void setUp() {
        store = mock(PlatformStore.class);
        DistributedLockService lockService = mock(DistributedLockService.class);
        savedRecord = new AtomicReference<>();

        when(lockService.withLock(anyString(), any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(1);
            return supplier.get();
        });
        when(store.inTransaction(any())).thenAnswer(invocation -> {
            Supplier<?> supplier = invocation.getArgument(0);
            return supplier.get();
        });
        when(store.readIdempotencyKey(eq("lead"), anyString())).thenAnswer(invocation -> savedRecord.get());
        doAnswer(invocation -> {
            savedRecord.set(invocation.getArgument(0));
            return null;
        }).when(store).writeIdempotencyKey(any());

        service = new IdempotencyService(store, lockService, new ObjectMapper());
    }

    @Test
    void sameKeyAndSameRequestReturnsExistingLeadWithoutCallingCreatorAgain() {
        LeadCreateRequest request = request("Java", "13800138000");
        Lead created = lead("LEAD-1");
        Lead loaded = lead("LEAD-1");
        AtomicInteger creatorCalls = new AtomicInteger();

        Lead first = service.executeIdempotent(
                "lead",
                "same-key",
                request,
                ignored -> {
                    creatorCalls.incrementAndGet();
                    return new IdempotencyService.IdempotentResult<>("Lead", created.getId(), created);
                },
                ignored -> loaded
        );

        Lead second = service.executeIdempotent(
                "lead",
                "same-key",
                request,
                ignored -> {
                    creatorCalls.incrementAndGet();
                    fail("existing idempotency record must not call creator");
                    return null;
                },
                ignored -> loaded
        );

        assertEquals("LEAD-1", first.getId());
        assertEquals("LEAD-1", second.getId());
        assertEquals(1, creatorCalls.get());
        verify(store, times(1)).writeIdempotencyKey(any());
    }

    @Test
    void sameKeyWithDifferentRequestIsRejectedWithoutCreatingAnotherLead() {
        LeadCreateRequest firstRequest = request("Java", "13800138000");
        LeadCreateRequest secondRequest = request("Vue", "13800138000");

        service.executeIdempotent(
                "lead",
                "same-key",
                firstRequest,
                ignored -> new IdempotencyService.IdempotentResult<>("Lead", "LEAD-1", lead("LEAD-1")),
                ignored -> lead("LEAD-1")
        );

        assertThrows(BadRequestException.class, () -> service.executeIdempotent(
                "lead",
                "same-key",
                secondRequest,
                ignored -> {
                    fail("conflicting request must not create another lead");
                    return null;
                },
                ignored -> {
                    fail("conflicting request must not load existing resource");
                    return null;
                }
        ));
        verify(store, times(1)).writeIdempotencyKey(any());
    }

    private LeadCreateRequest request(String stack, String contact) {
        LeadCreateRequest request = new LeadCreateRequest();
        request.setProjectType("毕业设计");
        request.setVisualStyle("商务系统风");
        request.setTechStack(stack);
        request.setContact(contact);
        return request;
    }

    private Lead lead(String id) {
        Lead lead = new Lead();
        lead.setId(id);
        return lead;
    }
}
