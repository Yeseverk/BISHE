package com.bishe.platform.service;

import com.bishe.platform.model.StylePreset;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class StylePresetService {
    private static final Set<String> PRESET_STATUSES = Set.of("ACTIVE", "INACTIVE");
    private static final Pattern HEX_COLOR = Pattern.compile("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$");
    private static final List<String> DEFAULT_PALETTE = List.of("#40f2ff", "#b7ff4a", "#ff4d9d");

    private final PlatformStore store;
    private final AuditService auditService;

    public StylePresetService(PlatformStore store, AuditService auditService) {
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized List<StylePreset> publicPresets() {
        return presets().stream()
                .filter(preset -> "ACTIVE".equals(preset.getStatus()))
                .toList();
    }

    public synchronized List<StylePreset> presets() {
        List<StylePreset> presets = store.readStylePresets();
        if (presets.isEmpty()) {
            presets = seedPresets();
            store.writeStylePresets(presets);
        }
        presets.sort(Comparator.comparing(StylePreset::getName));
        return presets;
    }

    public synchronized StylePreset upsert(Map<String, String> payload, String actor) {
        Map<String, String> safePayload = payload == null ? Map.of() : payload;
        String id = cleanText(safePayload.get("id"), IdGenerator.next("STYLE"), 64);
        List<StylePreset> presets = presets();
        StylePreset target = presets.stream()
                .filter(preset -> id.equals(preset.getId()))
                .findFirst()
                .orElseGet(() -> {
                    StylePreset preset = new StylePreset();
                    preset.setId(id);
                    presets.add(preset);
                    return preset;
                });
        target.setName(cleanText(safePayload.get("name"), target.getName() == null ? "商业视觉风格" : target.getName(), 40));
        target.setTone(cleanText(safePayload.get("tone"), target.getTone() == null ? "Premium" : target.getTone(), 48));
        target.setCommercialHook(cleanText(safePayload.get("commercialHook"), target.getCommercialHook() == null ? "" : target.getCommercialHook(), 180));
        target.setPalette(parsePalette(safePayload.get("palette"), target.getPalette()));
        target.setHeroDirection(cleanText(safePayload.get("heroDirection"), target.getHeroDirection() == null ? "" : target.getHeroDirection(), 160));
        target.setFormDirection(cleanText(safePayload.get("formDirection"), target.getFormDirection() == null ? "" : target.getFormDirection(), 160));
        target.setTableDirection(cleanText(safePayload.get("tableDirection"), target.getTableDirection() == null ? "" : target.getTableDirection(), 160));
        target.setChartDirection(cleanText(safePayload.get("chartDirection"), target.getChartDirection() == null ? "" : target.getChartDirection(), 160));
        target.setMotionDirection(cleanText(safePayload.get("motionDirection"), target.getMotionDirection() == null ? "" : target.getMotionDirection(), 160));
        target.setStatus(normalizeStatus(safePayload.get("status"), target.getStatus() == null ? "ACTIVE" : target.getStatus()));
        target.setUpdatedAt(LocalDateTime.now());
        store.writeStylePresets(presets);
        auditService.log(actor, "UPSERT_STYLE_PRESET", "style-preset", target.getId(), target.getName() + " / " + target.getTone());
        auditService.notify("admin", "STYLE_PRESET_UPDATED", "视觉风格库已更新", target.getName(), "INFO");
        return target;
    }

    private List<StylePreset> seedPresets() {
        List<StylePreset> presets = new ArrayList<>();
        presets.add(preset("STYLE-CYBER", "科技数据风", "Cyber dashboard", "第一屏要像数据作战室，适合展示型项目和前后端分离路线。",
                List.of("#40f2ff", "#b7ff4a", "#ff4d9d"),
                "全屏仪表盘视觉、动态指标、强对比 CTA",
                "深色玻璃表单、发光选项、步骤式配置",
                "紧凑高亮表格、状态标签、风险色提示",
                "漏斗、排行、现金流卡片组合",
                "微弱扫光、进度条流动、卡片悬浮"));
        presets.add(preset("STYLE-BLACK-GOLD", "暗色高级风", "Black premium", "用黑金、冷光和大面积产品截图做信任感，适合强调高价感。",
                List.of("#ffd36a", "#52f5d7", "#ff4d8d"),
                "黑金 Hero、强品牌标题、沉浸式产品舞台",
                "大输入框、低透明玻璃、付款前确认区",
                "深色行分隔、金额高亮、审核动作突出",
                "金色财务指标、进度环、交付状态轨迹",
                "按钮发光、轻量数字跳动、背景网格"));
        presets.add(preset("STYLE-ACADEMIC", "学院蓝专业风", "Academic pro", "保留学校能接受的稳重感，同时让页面不再像默认模板。",
                List.of("#2678ff", "#29d3a2", "#f6b044"),
                "蓝白学术 Hero、清晰流程、答辩材料露出",
                "分组表单、说明文字克制、错误提示明确",
                "蓝色表头、审核列、数据表可扫读",
                "柱状统计、预约热度、审核通过率",
                "轻过渡、少装饰、强调可读性"));
        return presets;
    }

    private StylePreset preset(String id, String name, String tone, String hook, List<String> palette, String hero, String form, String table, String chart, String motion) {
        StylePreset preset = new StylePreset();
        preset.setId(id);
        preset.setName(name);
        preset.setTone(tone);
        preset.setCommercialHook(hook);
        preset.setPalette(palette);
        preset.setHeroDirection(hero);
        preset.setFormDirection(form);
        preset.setTableDirection(table);
        preset.setChartDirection(chart);
        preset.setMotionDirection(motion);
        preset.setUpdatedAt(LocalDateTime.now());
        return preset;
    }

    private List<String> parsePalette(String value, List<String> fallback) {
        if (value == null || value.isBlank()) {
            return fallback == null || fallback.isEmpty() ? DEFAULT_PALETTE : fallback;
        }
        List<String> palette = Arrays.stream(value.split(","))
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(item -> HEX_COLOR.matcher(item).matches())
                .distinct()
                .limit(5)
                .toList();
        return palette.isEmpty() ? DEFAULT_PALETTE : palette;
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
        return PRESET_STATUSES.contains(status) ? status : "INACTIVE";
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
