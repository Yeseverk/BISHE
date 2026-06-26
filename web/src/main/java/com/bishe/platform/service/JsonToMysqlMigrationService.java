package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class JsonToMysqlMigrationService {
    private final AppProperties properties;
    private final JsonStore jsonStore;
    private final PlatformStore targetStore;
    private final AuditService auditService;

    public JsonToMysqlMigrationService(AppProperties properties, JsonStore jsonStore, PlatformStore targetStore, AuditService auditService) {
        this.properties = properties;
        this.jsonStore = jsonStore;
        this.targetStore = targetStore;
        this.auditService = auditService;
    }

    public synchronized Map<String, Object> preview() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("checkedAt", LocalDateTime.now());
        result.put("persistenceMode", properties.getPersistenceMode());
        result.put("dataDir", properties.getDataDir());
        result.put("jdbcMode", isJdbcMode());
        result.put("mysqlMode", isJdbcMode());
        result.put("source", counts(jsonStore));
        result.put("target", targetStore == jsonStore ? Map.of("sameAsSource", true) : counts(targetStore));
        result.put("strategy", "idempotent-upsert");
        result.put("executable", isJdbcMode() && targetStore != jsonStore);
        return result;
    }

    public synchronized Map<String, Object> importAll(String actor, boolean dryRun) {
        requireJdbcMode();
        Map<String, Integer> source = counts(jsonStore);
        Map<String, Integer> before = counts(targetStore);
        if (!dryRun) {
            targetStore.inTransaction(() -> {
                writeAllFromJson();
                return null;
            });
            auditService.log(actor, "IMPORT_JSON_TO_MYSQL", "migration", "json-to-mysql", "已从 JSON 数据目录幂等导入 MySQL");
            auditService.notify("admin", "JSON_TO_MYSQL_IMPORTED", "JSON 数据已导入 MySQL", "导入策略：幂等 upsert", "IMPORTANT");
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("executedAt", LocalDateTime.now());
        result.put("dryRun", dryRun);
        result.put("strategy", "idempotent-upsert");
        result.put("source", source);
        result.put("targetBefore", before);
        result.put("targetAfter", dryRun ? before : counts(targetStore));
        return result;
    }

    private void writeAllFromJson() {
        targetStore.writeAdminUsers(jsonStore.readAdminUsers());
        targetStore.writeStudentAccounts(jsonStore.readStudentAccounts());
        targetStore.writeLeads(jsonStore.readLeads());
        targetStore.writeQuotes(jsonStore.readQuotes());
        targetStore.writeOrders(jsonStore.readOrders());
        targetStore.writePayments(jsonStore.readPayments());
        targetStore.writeRefunds(jsonStore.readRefunds());
        targetStore.writeDeliverables(jsonStore.readDeliverables());
        targetStore.writeTickets(jsonStore.readTickets());
        targetStore.writeTemplates(jsonStore.readTemplates());
        targetStore.writeContentBlocks(jsonStore.readContentBlocks());
        targetStore.writeQuoteRules(jsonStore.readQuoteRules());
        targetStore.writeStylePresets(jsonStore.readStylePresets());
        targetStore.writeServicePackages(jsonStore.readServicePackages());
        targetStore.writeSchoolRequirements(jsonStore.readSchoolRequirements());
        targetStore.writeLogs(jsonStore.readLogs());
        targetStore.writeNotifications(jsonStore.readNotifications());
        targetStore.writeTrafficEvents(jsonStore.readTrafficEvents());
        targetStore.writeBackupSnapshots(jsonStore.readBackupSnapshots());
    }

    private Map<String, Integer> counts(PlatformStore store) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("adminUsers", store.readAdminUsers().size());
        counts.put("studentAccounts", store.readStudentAccounts().size());
        counts.put("leads", store.readLeads().size());
        counts.put("quotes", store.readQuotes().size());
        counts.put("orders", store.readOrders().size());
        counts.put("payments", store.readPayments().size());
        counts.put("refunds", store.readRefunds().size());
        counts.put("deliverables", store.readDeliverables().size());
        counts.put("tickets", store.readTickets().size());
        counts.put("templates", store.readTemplates().size());
        counts.put("contentBlocks", store.readContentBlocks().size());
        counts.put("quoteRules", store.readQuoteRules().size());
        counts.put("stylePresets", store.readStylePresets().size());
        counts.put("servicePackages", store.readServicePackages().size());
        counts.put("schoolRequirements", store.readSchoolRequirements().size());
        counts.put("operationLogs", store.readLogs().size());
        counts.put("notifications", store.readNotifications().size());
        counts.put("trafficEvents", store.readTrafficEvents().size());
        counts.put("backupSnapshots", store.readBackupSnapshots().size());
        return counts;
    }

    private void requireJdbcMode() {
        if (!isJdbcMode() || targetStore == jsonStore) {
            throw new IllegalStateException("JSON 到 MySQL 导入仅允许在 app.persistence-mode=jdbc/mysql 且目标 Store 为 JDBC 时执行");
        }
    }

    private boolean isJdbcMode() {
        String mode = properties.getPersistenceMode();
        return "jdbc".equalsIgnoreCase(mode) || "mysql".equalsIgnoreCase(mode);
    }
}
