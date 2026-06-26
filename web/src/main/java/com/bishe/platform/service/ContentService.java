package com.bishe.platform.service;

import com.bishe.platform.model.ContentBlock;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ContentService {
    private static final Set<String> CONTENT_STATUSES = Set.of("PUBLISHED", "DRAFT", "ARCHIVED");
    private static final Set<String> CTA_TARGETS = Set.of("home", "studio", "cases", "routes", "orders", "account", "admin", "payment");

    private final PlatformStore store;
    private final AuditService auditService;

    public ContentService(PlatformStore store, AuditService auditService) {
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized List<ContentBlock> publicBlocks() {
        return blocks().stream()
                .filter(block -> "PUBLISHED".equals(block.getStatus()))
                .toList();
    }

    public synchronized List<ContentBlock> blocks() {
        List<ContentBlock> blocks = store.readContentBlocks();
        if (blocks.isEmpty()) {
            blocks = seedBlocks();
            store.writeContentBlocks(blocks);
        }
        blocks.sort(Comparator.comparing(ContentBlock::getSortOrder));
        return blocks;
    }

    public synchronized ContentBlock upsert(Map<String, String> payload, String actor) {
        Map<String, String> safePayload = payload == null ? Map.of() : payload;
        String id = cleanText(safePayload.get("id"), IdGenerator.next("CMS"), 64);
        List<ContentBlock> blocks = blocks();
        ContentBlock target = blocks.stream()
                .filter(block -> id.equals(block.getId()))
                .findFirst()
                .orElseGet(() -> {
                    ContentBlock block = new ContentBlock();
                    block.setId(id);
                    blocks.add(0, block);
                    return block;
                });
        target.setSlot(cleanText(safePayload.get("slot"), target.getSlot() == null ? "homepage" : target.getSlot(), 48));
        target.setTitle(cleanText(safePayload.get("title"), target.getTitle() == null ? "运营内容" : target.getTitle(), 80));
        target.setSubtitle(cleanText(safePayload.get("subtitle"), target.getSubtitle() == null ? "Commercial Story" : target.getSubtitle(), 80));
        target.setBody(cleanText(safePayload.get("body"), target.getBody() == null ? "" : target.getBody(), 320));
        target.setCtaLabel(cleanText(safePayload.get("ctaLabel"), target.getCtaLabel() == null ? "查看方案" : target.getCtaLabel(), 24));
        target.setCtaTarget(normalizeTarget(safePayload.get("ctaTarget"), target.getCtaTarget() == null ? "studio" : target.getCtaTarget()));
        target.setVisualTag(cleanText(safePayload.get("visualTag"), target.getVisualTag() == null ? "premium" : target.getVisualTag(), 40));
        target.setStatus(normalizeStatus(safePayload.get("status"), target.getStatus() == null ? "PUBLISHED" : target.getStatus()));
        target.setSortOrder(parseInt(safePayload.get("sortOrder"), target.getSortOrder(), 0, 999));
        target.setUpdatedAt(LocalDateTime.now());
        store.writeContentBlocks(blocks);
        auditService.log(actor, "UPSERT_CONTENT", "content", target.getId(), target.getSlot() + " / " + target.getTitle());
        auditService.notify("admin", "CONTENT_UPDATED", "运营内容已更新", target.getTitle(), "INFO");
        return target;
    }

    private List<ContentBlock> seedBlocks() {
        List<ContentBlock> blocks = new ArrayList<>();
        blocks.add(block("CMS-HERO", "homepage-hero", "Java 毕设，也要像商业系统一样交付", "Premium Java Project Service", "从选题、技术路线、功能模块、页面质感、报价边界到订单交付，统一包装成一套可咨询、可支付、可追踪、可复盘的项目服务流程。", "获取项目方案", "studio", "premium-service", 10));
        blocks.add(block("CMS-FAQ-PRICE", "faq", "为什么不直接展示最终价格？", "Pricing Logic", "价格需要绑定技术路线、模块数量、工期和交付材料，先评估再报价更可控。", "查看报价规则", "admin", "pricing", 20));
        blocks.add(block("CMS-CASE-VUE", "case", "Spring Boot + Vue 展示增强路线", "Case Library", "适合希望页面显得高级、后台看板有冲击力的展示型学生。", "查看案例", "cases", "vue-premium", 30));
        return blocks;
    }

    private ContentBlock block(String id, String slot, String title, String subtitle, String body, String ctaLabel, String ctaTarget, String visualTag, int sortOrder) {
        ContentBlock block = new ContentBlock();
        block.setId(id);
        block.setSlot(slot);
        block.setTitle(title);
        block.setSubtitle(subtitle);
        block.setBody(body);
        block.setCtaLabel(ctaLabel);
        block.setCtaTarget(ctaTarget);
        block.setVisualTag(visualTag);
        block.setSortOrder(sortOrder);
        block.setUpdatedAt(LocalDateTime.now());
        return block;
    }

    private int parseInt(String value, int fallback, int min, int max) {
        try {
            int parsed = value == null ? fallback : Integer.parseInt(value.trim());
            return Math.max(min, Math.min(max, parsed));
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String cleanText(String value, String fallback, int maxLength) {
        String cleaned = defaultText(value, fallback)
                .replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.length() > maxLength) {
            return cleaned.substring(0, maxLength);
        }
        return cleaned;
    }

    private String normalizeStatus(String value, String fallback) {
        String status = cleanText(value, fallback, 20).toUpperCase();
        return CONTENT_STATUSES.contains(status) ? status : "DRAFT";
    }

    private String normalizeTarget(String value, String fallback) {
        String target = cleanText(value, fallback, 32).toLowerCase();
        return CTA_TARGETS.contains(target) ? target : "studio";
    }
}
