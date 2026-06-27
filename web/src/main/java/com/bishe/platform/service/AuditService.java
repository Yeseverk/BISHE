package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.AdminUser;
import com.bishe.platform.model.NotificationItem;
import com.bishe.platform.model.OperationLog;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditService {
    private final PlatformStore store;
    private final AppProperties properties;

    public AuditService(PlatformStore store, AppProperties properties) {
        this.store = store;
        this.properties = properties;
    }

    public synchronized OperationLog log(String actor, String action, String targetType, String targetId, String content) {
        OperationLog log = new OperationLog();
        log.setId(IdGenerator.next("LOG"));
        log.setActor(PrivacySanitizer.maskSensitiveText(resolveActor(actor)));
        log.setAction(defaultText(action, "operate"));
        log.setTargetType(defaultText(targetType, "unknown"));
        log.setTargetId(defaultText(targetId, ""));
        log.setContent(PrivacySanitizer.maskSensitiveText(defaultText(content, "")));
        log.setCreatedAt(LocalDateTime.now());
        List<OperationLog> logs = store.readLogs();
        logs.add(0, log);
        logs = retainNewest(logs, properties.getAuditLogLimit());
        store.writeLogs(logs);
        return log;
    }

    public synchronized NotificationItem notify(String audience, String scene, String title, String content, String level) {
        NotificationItem item = new NotificationItem();
        item.setId(IdGenerator.next("NOTICE"));
        item.setAudience(defaultText(audience, "admin"));
        item.setScene(defaultText(scene, "general"));
        item.setTitle(PrivacySanitizer.maskSensitiveText(defaultText(title, "系统通知")));
        item.setContent(PrivacySanitizer.maskSensitiveText(defaultText(content, "")));
        item.setLevel(defaultText(level, "INFO"));
        item.setRead(false);
        item.setCreatedAt(LocalDateTime.now());
        List<NotificationItem> notifications = store.readNotifications();
        notifications.add(0, item);
        notifications = retainNewest(notifications, properties.getNotificationLimit());
        store.writeNotifications(notifications);
        return item;
    }

    public List<OperationLog> logs() {
        return store.readLogs();
    }

    public List<NotificationItem> notifications() {
        return store.readNotifications();
    }

    public synchronized NotificationItem markRead(String id) {
        List<NotificationItem> notifications = store.readNotifications();
        NotificationItem target = null;
        for (NotificationItem item : notifications) {
            if (item.getId().equals(id)) {
                item.setRead(true);
                target = item;
                break;
            }
        }
        if (target == null) {
            throw new com.bishe.platform.common.NotFoundException("通知不存在");
        }
        store.writeNotifications(notifications);
        return target;
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String resolveActor(String actor) {
        String currentActor = AuditContext.currentActor();
        String cleanActor = defaultText(actor, "");
        if (!currentActor.isBlank() && (cleanActor.isBlank() || "admin".equalsIgnoreCase(cleanActor) || "system".equalsIgnoreCase(cleanActor))) {
            return displayActor(currentActor);
        }
        return defaultText(displayActor(cleanActor), "system");
    }

    private String displayActor(String actor) {
        if (actor == null || actor.isBlank()) {
            return actor;
        }
        return store.readAdminUsers().stream()
                .filter(user -> actor.equals(user.getId()))
                .map(AdminUser::getName)
                .filter(name -> name != null && !name.isBlank())
                .findFirst()
                .orElse(actor);
    }

    private <T> List<T> retainNewest(List<T> items, int limit) {
        if (limit <= 0 || items.size() <= limit) {
            return items;
        }
        return items.subList(0, limit);
    }
}
