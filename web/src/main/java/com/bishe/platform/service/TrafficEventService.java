package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import com.bishe.platform.model.TrafficEvent;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.Locale;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TrafficEventService {
    private static final Set<String> SUPPORTED_EVENT_TYPES = Set.of(
            "PAGE_VIEW",
            "CTA_CLICK",
            "FORM_SUBMIT",
            "ACCOUNT_LOGIN",
            "PAYMENT_START",
            "ORDER_QUERY",
            "CUSTOM"
    );

    private final PlatformStore store;
    private final AppProperties properties;

    public TrafficEventService(PlatformStore store, AppProperties properties) {
        this.store = store;
        this.properties = properties;
    }

    public synchronized TrafficEvent record(Map<String, String> payload) {
        Map<String, String> safePayload = payload == null ? Map.of() : payload;
        TrafficEvent event = new TrafficEvent();
        event.setId(IdGenerator.next("EVT"));
        event.setSessionId(cleanText(safePayload.get("sessionId"), "anonymous", 80));
        event.setEventType(normalizeEventType(safePayload.get("eventType")));
        event.setPage(cleanText(safePayload.get("page"), "unknown", 60));
        event.setTarget(cleanText(safePayload.get("target"), "", 80));
        event.setSource(cleanText(safePayload.get("source"), "frontend", 40));
        event.setDetail(cleanText(safePayload.get("detail"), "", 240));
        event.setCreatedAt(LocalDateTime.now());

        List<TrafficEvent> events = store.readTrafficEvents();
        events.add(0, event);
        int limit = properties.getTrafficEventLimit();
        if (limit > 0 && events.size() > limit) {
            events = events.subList(0, limit);
        }
        store.writeTrafficEvents(events);
        return event;
    }

    public List<TrafficEvent> events() {
        return store.readTrafficEvents().stream()
                .sorted(Comparator.comparing(TrafficEvent::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public Map<String, Object> analytics() {
        List<TrafficEvent> events = events();
        long pageViews = events.stream().filter(event -> "PAGE_VIEW".equals(event.getEventType())).count();
        long ctaClicks = events.stream().filter(event -> "CTA_CLICK".equals(event.getEventType())).count();
        long uniqueSessions = events.stream()
                .map(TrafficEvent::getSessionId)
                .filter(session -> session != null && !session.isBlank())
                .distinct()
                .count();

        Map<String, Long> byPage = rank(events.stream()
                .collect(Collectors.groupingBy(event -> defaultText(event.getPage(), "unknown"), Collectors.counting())));
        Map<String, Long> byEventType = rank(events.stream()
                .collect(Collectors.groupingBy(event -> defaultText(event.getEventType(), "UNKNOWN"), Collectors.counting())));
        Map<String, Long> byTarget = rank(events.stream()
                .filter(event -> event.getTarget() != null && !event.getTarget().isBlank())
                .collect(Collectors.groupingBy(TrafficEvent::getTarget, Collectors.counting())));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalEvents", events.size());
        result.put("pageViews", pageViews);
        result.put("ctaClicks", ctaClicks);
        result.put("uniqueSessions", uniqueSessions);
        result.put("byPage", byPage);
        result.put("byEventType", byEventType);
        result.put("byTarget", byTarget);
        result.put("recent", events.stream().limit(8).toList());
        return result;
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String cleanText(String value, String fallback, int maxLength) {
        String cleaned = value == null ? "" : value
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.isBlank()) {
            cleaned = fallback;
        }
        if (cleaned.length() > maxLength) {
            return cleaned.substring(0, maxLength);
        }
        return cleaned;
    }

    private String normalizeEventType(String value) {
        String eventType = cleanText(value, "PAGE_VIEW", 40)
                .replace('-', '_')
                .replace(' ', '_')
                .toUpperCase(Locale.ROOT);
        return SUPPORTED_EVENT_TYPES.contains(eventType) ? eventType : "CUSTOM";
    }

    private Map<String, Long> rank(Map<String, Long> source) {
        return source.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (first, second) -> first, LinkedHashMap::new));
    }
}
