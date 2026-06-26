package com.bishe.platform.service;

import com.bishe.platform.model.SchoolRequirement;
import com.bishe.platform.model.ServicePackage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class CommerceCatalogService {
    private final PlatformStore store;
    private final AuditService auditService;

    public CommerceCatalogService(PlatformStore store, AuditService auditService) {
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized List<ServicePackage> publicPackages() {
        return packages().stream()
                .filter(item -> "ACTIVE".equals(item.getStatus()))
                .toList();
    }

    public synchronized List<SchoolRequirement> publicRequirements() {
        return schoolRequirements().stream()
                .filter(item -> "ACTIVE".equals(item.getStatus()))
                .toList();
    }

    public synchronized List<ServicePackage> packages() {
        List<ServicePackage> packages = store.readServicePackages();
        if (packages.isEmpty()) {
            packages = seedPackages();
            store.writeServicePackages(packages);
        }
        packages.sort(Comparator.comparing(ServicePackage::getSortOrder));
        return packages;
    }

    public synchronized List<SchoolRequirement> schoolRequirements() {
        List<SchoolRequirement> requirements = store.readSchoolRequirements();
        if (requirements.isEmpty()) {
            requirements = seedRequirements();
            store.writeSchoolRequirements(requirements);
        }
        requirements.sort(Comparator.comparing(SchoolRequirement::getSortOrder));
        return requirements;
    }

    public synchronized ServicePackage upsertPackage(Map<String, String> payload, String actor) {
        String id = defaultText(cleanText(payload.get("id"), 40), IdGenerator.next("PKG"));
        List<ServicePackage> packages = packages();
        ServicePackage target = packages.stream()
                .filter(item -> id.equals(item.getId()))
                .findFirst()
                .orElseGet(() -> {
                    ServicePackage created = new ServicePackage();
                    created.setId(id);
                    packages.add(created);
                    return created;
                });
        target.setName(defaultText(cleanText(payload.get("name"), 40), defaultText(target.getName(), "商业套餐")));
        target.setBadge(defaultText(cleanText(payload.get("badge"), 20), defaultText(target.getBadge(), "推荐")));
        target.setTargetUser(defaultText(cleanText(payload.get("targetUser"), 40), defaultText(target.getTargetUser(), "标准型学生")));
        target.setDescription(defaultText(cleanText(payload.get("description"), 240), defaultText(target.getDescription(), "")));
        target.setAnchorPrice(parseMoney(payload.get("anchorPrice"), target.getAnchorPrice(), BigDecimal.ZERO, BigDecimal.valueOf(99999), BigDecimal.ZERO, 0));
        target.setDepositRate(parseMoney(payload.get("depositRate"), target.getDepositRate(), new BigDecimal("0.20"), new BigDecimal("0.80"), new BigDecimal("0.35"), 2));
        target.setIncludedItems(parseList(payload.get("includedItems"), target.getIncludedItems(), 8, 50));
        target.setBoundaries(parseList(payload.get("boundaries"), target.getBoundaries(), 6, 70));
        target.setVisualLevel(defaultText(cleanText(payload.get("visualLevel"), 24), defaultText(target.getVisualLevel(), "标准")));
        target.setDeliveryCycle(defaultText(cleanText(payload.get("deliveryCycle"), 30), defaultText(target.getDeliveryCycle(), "按评估确认")));
        target.setSortOrder(clamp(parseInt(payload.get("sortOrder"), target.getSortOrder()), 0, 9999));
        target.setStatus(normalizeStatus(payload.get("status"), target.getStatus()));
        if (target.getIncludedItems().size() < 2) {
            throw new IllegalArgumentException("套餐至少需要 2 项有效包含内容");
        }
        if (target.getBoundaries().size() < 2) {
            throw new IllegalArgumentException("套餐至少需要 2 项有效服务边界");
        }
        target.setUpdatedAt(LocalDateTime.now());
        store.writeServicePackages(packages);
        auditService.log(actor, "UPSERT_SERVICE_PACKAGE", "service-package", target.getId(), target.getName() + " / " + target.getAnchorPrice());
        auditService.notify("admin", "PACKAGE_UPDATED", "服务套餐已更新", target.getName(), "INFO");
        return target;
    }

    public synchronized SchoolRequirement upsertRequirement(Map<String, String> payload, String actor) {
        String id = defaultText(cleanText(payload.get("id"), 40), IdGenerator.next("REQ"));
        List<SchoolRequirement> requirements = schoolRequirements();
        SchoolRequirement target = requirements.stream()
                .filter(item -> id.equals(item.getId()))
                .findFirst()
                .orElseGet(() -> {
                    SchoolRequirement created = new SchoolRequirement();
                    created.setId(id);
                    requirements.add(created);
                    return created;
                });
        target.setScenario(defaultText(cleanText(payload.get("scenario"), 60), defaultText(target.getScenario(), "学校要求场景")));
        target.setMatchKeyword(defaultText(cleanText(payload.get("matchKeyword"), 40), defaultText(target.getMatchKeyword(), "")));
        target.setRecommendedStack(defaultText(cleanText(payload.get("recommendedStack"), 100), defaultText(target.getRecommendedStack(), "Spring Boot + Vue3 + Element Plus + MySQL")));
        target.setRecommendedPackage(defaultText(cleanText(payload.get("recommendedPackage"), 40), defaultText(target.getRecommendedPackage(), "标准答辩版")));
        target.setRequiredMaterials(parseList(payload.get("requiredMaterials"), target.getRequiredMaterials(), 8, 60));
        target.setRiskWarnings(parseList(payload.get("riskWarnings"), target.getRiskWarnings(), 8, 70));
        target.setReplyScript(defaultText(cleanText(payload.get("replyScript"), 260), defaultText(target.getReplyScript(), "")));
        target.setSortOrder(clamp(parseInt(payload.get("sortOrder"), target.getSortOrder()), 0, 9999));
        target.setStatus(normalizeStatus(payload.get("status"), target.getStatus()));
        target.setUpdatedAt(LocalDateTime.now());
        store.writeSchoolRequirements(requirements);
        auditService.log(actor, "UPSERT_SCHOOL_REQUIREMENT", "school-requirement", target.getId(), target.getScenario());
        auditService.notify("admin", "SCHOOL_REQUIREMENT_UPDATED", "学校要求库已更新", target.getScenario(), "INFO");
        return target;
    }

    private List<ServicePackage> seedPackages() {
        List<ServicePackage> packages = new ArrayList<>();
        packages.add(pkg("PKG-BASIC", "基础稳妥版", "预算友好", "基础型学生", "围绕能运行、能演示、能讲清楚来规划，适合学校要求传统或预算有限的同学。", 1600, "0.35",
                List.of("项目方案规划", "数据库设计", "部署运行说明", "源码结构说明"),
                List.of("不包含复杂前端定制", "新增模块需重新评估", "不承诺答辩结果"),
                "稳妥", "15-30 天", 10));
        packages.add(pkg("PKG-STANDARD", "标准答辩版", "成交主推", "标准型学生", "覆盖完整后台、核心接口、答辩演示材料，适合大多数 Spring Boot 或 SSM 毕设。", 2600, "0.35",
                List.of("项目方案", "标准页面风格", "数据库设计", "核心接口说明", "部署运行说明", "答辩演示梳理"),
                List.of("包含一轮需求微调", "价格绑定确认需求单", "学校格式变化需单独评估"),
                "专业", "20-35 天", 20));
        packages.add(pkg("PKG-PREMIUM", "增强展示版", "视觉溢价", "展示型学生", "强调科技风、暗色高级风、统计看板和作品集式案例展示，让项目第一眼更有付费感。", 3600, "0.35",
                List.of("标准答辩版全部内容", "页面风格定制", "数据统计展示", "更完整演示数据", "两轮需求微调"),
                List.of("不做不合规承诺", "复杂大屏和移动端另评估", "尾款前确认完整交付范围"),
                "高级", "25-45 天", 30));
        packages.add(pkg("PKG-URGENT", "紧急加急版", "限时排期", "工期紧急学生", "7-15 天内优先复用成熟模板，限制功能范围，突出可运行和可演示。", 4200, "0.5",
                List.of("快速需求确认", "模板优先复用", "部署运行支持", "答辩演示梳理"),
                List.of("必须限制功能范围", "不承诺复杂定制", "加急费用单独计算"),
                "效率", "7-15 天", 40));
        return packages;
    }

    private List<SchoolRequirement> seedRequirements() {
        List<SchoolRequirement> requirements = new ArrayList<>();
        requirements.add(req("REQ-JSP", "老师指定 JSP/Tomcat", "JSP", "JavaWeb + Servlet + JSP + Tomcat + MySQL", "基础稳妥版",
                List.of("Tomcat 部署说明", "数据库 SQL", "源码结构说明"),
                List.of("传统技术栈页面不要过度前后端分离", "重点讲 Servlet、JSP、DAO 分层"),
                "可以按老师指定 JSP/Tomcat 来规划，页面会尽量做得清楚专业，但部署方式保持学校要求。", 10));
        requirements.add(req("REQ-SSM", "学校要求 SSM 分层", "SSM", "SSM + JSP + Bootstrap + MySQL", "标准答辩版",
                List.of("Controller/Service/Mapper 说明", "数据库设计", "部署运行说明"),
                List.of("MyBatis 映射和分层要能讲清", "模块数量控制在可答辩范围"),
                "SSM 路线适合标准答辩，重点整理三层架构、数据库和核心业务流程。", 20));
        requirements.add(req("REQ-VUE", "允许前后端分离展示", "Vue", "Spring Boot + Vue3 + Element Plus + MySQL", "增强展示版",
                List.of("接口说明", "前端页面结构", "数据库设计", "答辩演示梳理"),
                List.of("接口和跨域配置要提前确认", "页面效果越高级越要控制功能边界"),
                "如果学校允许 Vue，建议做增强展示版，视觉更容易拉开差距，但仍以可讲清为准。", 30));
        requirements.add(req("REQ-URGENT", "7-15 天内交付", "7", "成熟模板优先", "紧急加急版",
                List.of("最小确认需求单", "部署运行说明", "演示数据"),
                List.of("必须限制模块", "优先复用模板", "不承诺复杂定制"),
                "工期紧急时建议先锁定最小可演示范围，模板优先，新增需求排到下一阶段。", 40));
        return requirements;
    }

    private ServicePackage pkg(String id, String name, String badge, String targetUser, String description, int anchorPrice, String depositRate, List<String> includedItems, List<String> boundaries, String visualLevel, String deliveryCycle, int sortOrder) {
        ServicePackage item = new ServicePackage();
        item.setId(id);
        item.setName(name);
        item.setBadge(badge);
        item.setTargetUser(targetUser);
        item.setDescription(description);
        item.setAnchorPrice(BigDecimal.valueOf(anchorPrice));
        item.setDepositRate(new BigDecimal(depositRate));
        item.setIncludedItems(includedItems);
        item.setBoundaries(boundaries);
        item.setVisualLevel(visualLevel);
        item.setDeliveryCycle(deliveryCycle);
        item.setSortOrder(sortOrder);
        item.setUpdatedAt(LocalDateTime.now());
        return item;
    }

    private SchoolRequirement req(String id, String scenario, String matchKeyword, String stack, String packageName, List<String> materials, List<String> warnings, String script, int sortOrder) {
        SchoolRequirement item = new SchoolRequirement();
        item.setId(id);
        item.setScenario(scenario);
        item.setMatchKeyword(matchKeyword);
        item.setRecommendedStack(stack);
        item.setRecommendedPackage(packageName);
        item.setRequiredMaterials(materials);
        item.setRiskWarnings(warnings);
        item.setReplyScript(script);
        item.setSortOrder(sortOrder);
        item.setUpdatedAt(LocalDateTime.now());
        return item;
    }

    private List<String> parseList(String value, List<String> fallback, int maxSize, int maxItemLength) {
        if (value == null || value.isBlank()) {
            return fallback == null ? new ArrayList<>() : cleanList(fallback, maxSize, maxItemLength);
        }
        return cleanList(Arrays.asList(value.split("\\|")), maxSize, maxItemLength);
    }

    private BigDecimal parseMoney(String value, BigDecimal fallback, BigDecimal min, BigDecimal max, BigDecimal defaultValue, int scale) {
        BigDecimal parsed = fallback == null ? defaultValue : fallback;
        try {
            if (value != null && !value.isBlank()) {
                parsed = new BigDecimal(value.trim());
            }
        } catch (NumberFormatException exception) {
            parsed = fallback == null ? defaultValue : fallback;
        }
        if (parsed.compareTo(min) < 0) {
            parsed = min;
        }
        if (parsed.compareTo(max) > 0) {
            parsed = max;
        }
        return parsed.setScale(scale, RoundingMode.HALF_UP);
    }

    private int parseInt(String value, int fallback) {
        try {
            return value == null ? fallback : Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String cleanText(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    private List<String> cleanList(List<String> values, int maxSize, int maxItemLength) {
        if (values == null) {
            return new ArrayList<>();
        }
        LinkedHashSet<String> cleaned = new LinkedHashSet<>();
        for (String value : values) {
            String item = cleanText(value, maxItemLength);
            if (!item.isBlank()) {
                cleaned.add(item);
            }
            if (cleaned.size() >= maxSize) {
                break;
            }
        }
        return new ArrayList<>(cleaned);
    }

    private String normalizeStatus(String value, String fallback) {
        String status = defaultText(cleanText(value, 20), defaultText(fallback, "ACTIVE")).toUpperCase(Locale.ROOT);
        if ("ACTIVE".equals(status) || "INACTIVE".equals(status)) {
            return status;
        }
        return "ACTIVE";
    }

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
