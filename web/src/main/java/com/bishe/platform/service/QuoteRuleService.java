package com.bishe.platform.service;

import com.bishe.platform.model.Lead;
import com.bishe.platform.model.QuoteRule;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class QuoteRuleService {
    private static final Set<String> RULE_TYPES = Set.of("BASE_STACK", "STYLE", "EXTRA_MODULE", "EXTRA_MATERIAL", "URGENT");
    private static final BigDecimal MAX_RULE_AMOUNT = BigDecimal.valueOf(20000);

    private final PlatformStore store;
    private final AuditService auditService;

    public QuoteRuleService(PlatformStore store, AuditService auditService) {
        this.store = store;
        this.auditService = auditService;
    }

    public synchronized List<QuoteRule> rules() {
        List<QuoteRule> rules = store.readQuoteRules();
        if (rules.isEmpty()) {
            rules = seedRules();
            store.writeQuoteRules(rules);
        }
        rules.sort(Comparator.comparing(QuoteRule::getSortOrder));
        return rules;
    }

    public synchronized QuoteRule upsert(Map<String, String> payload, String actor) {
        Map<String, String> safePayload = payload == null ? Map.of() : payload;
        String id = cleanText(safePayload.get("id"), IdGenerator.next("RULE"), 64);
        List<QuoteRule> rules = rules();
        QuoteRule target = rules.stream()
                .filter(rule -> id.equals(rule.getId()))
                .findFirst()
                .orElseGet(() -> {
                    QuoteRule rule = new QuoteRule();
                    rule.setId(id);
                    rules.add(rule);
                    return rule;
                });
        target.setRuleType(normalizeRuleType(safePayload.get("ruleType"), target.getRuleType() == null ? "STYLE" : target.getRuleType()));
        target.setMatchKeyword(cleanText(safePayload.get("matchKeyword"), target.getMatchKeyword() == null ? "" : target.getMatchKeyword(), 60));
        target.setLabel(cleanText(safePayload.get("label"), target.getLabel() == null ? "报价规则" : target.getLabel(), 60));
        target.setAmount(parseMoney(safePayload.get("amount"), target.getAmount()));
        target.setDescription(cleanText(safePayload.get("description"), target.getDescription() == null ? "" : target.getDescription(), 180));
        target.setEnabled(Boolean.parseBoolean(cleanText(safePayload.get("enabled"), String.valueOf(target.isEnabled()), 8)));
        target.setSortOrder(parseInt(safePayload.get("sortOrder"), target.getSortOrder(), 0, 999));
        target.setUpdatedAt(LocalDateTime.now());
        store.writeQuoteRules(rules);
        auditService.log(actor, "UPSERT_QUOTE_RULE", "quote-rule", target.getId(), target.getRuleType() + " / " + target.getAmount());
        return target;
    }

    public BigDecimal baseAmount(Lead lead) {
        return rules().stream()
                .filter(QuoteRule::isEnabled)
                .filter(rule -> "BASE_STACK".equals(rule.getRuleType()))
                .filter(rule -> contains(lead.getTechStack(), rule.getMatchKeyword()))
                .max(Comparator.comparing(QuoteRule::getAmount))
                .map(QuoteRule::getAmount)
                .orElse(BigDecimal.valueOf(2400));
    }

    public BigDecimal styleAmount(Lead lead) {
        return rules().stream()
                .filter(QuoteRule::isEnabled)
                .filter(rule -> "STYLE".equals(rule.getRuleType()))
                .filter(rule -> contains(lead.getVisualStyle(), rule.getMatchKeyword()))
                .map(QuoteRule::getAmount)
                .findFirst()
                .orElse(BigDecimal.valueOf(200));
    }

    public BigDecimal moduleAmount(Lead lead) {
        BigDecimal unit = rules().stream()
                .filter(QuoteRule::isEnabled)
                .filter(rule -> "EXTRA_MODULE".equals(rule.getRuleType()))
                .findFirst()
                .map(QuoteRule::getAmount)
                .orElse(BigDecimal.valueOf(300));
        return unit.multiply(BigDecimal.valueOf(Math.max(0, lead.getModules().size() - 4)));
    }

    public BigDecimal materialAmount(Lead lead) {
        BigDecimal unit = rules().stream()
                .filter(QuoteRule::isEnabled)
                .filter(rule -> "EXTRA_MATERIAL".equals(rule.getRuleType()))
                .findFirst()
                .map(QuoteRule::getAmount)
                .orElse(BigDecimal.valueOf(200));
        return unit.multiply(BigDecimal.valueOf(Math.max(0, lead.getDeliverables().size() - 3)));
    }

    public BigDecimal urgentAmount(Lead lead) {
        return lead.getDeadline() != null && lead.getDeadline().contains("7")
                ? rules().stream()
                .filter(QuoteRule::isEnabled)
                .filter(rule -> "URGENT".equals(rule.getRuleType()))
                .findFirst()
                .map(QuoteRule::getAmount)
                .orElse(BigDecimal.valueOf(800))
                : BigDecimal.ZERO;
    }

    public List<String> matchedRuleLabels(Lead lead) {
        List<String> labels = new ArrayList<>();
        BigDecimal actualBase = baseAmount(lead);
        for (QuoteRule rule : rules()) {
            if (!rule.isEnabled()) {
                continue;
            }
            if ("BASE_STACK".equals(rule.getRuleType()) && contains(lead.getTechStack(), rule.getMatchKeyword()) && actualBase.compareTo(rule.getAmount()) == 0) {
                labels.add(rule.getLabel() + " +" + rule.getAmount());
            }
            if ("STYLE".equals(rule.getRuleType()) && contains(lead.getVisualStyle(), rule.getMatchKeyword())) {
                labels.add(rule.getLabel() + " +" + rule.getAmount());
            }
        }
        return labels;
    }

    private List<QuoteRule> seedRules() {
        List<QuoteRule> rules = new ArrayList<>();
        rules.add(rule("RULE-BASE-JAVAWEB", "BASE_STACK", "JavaWeb", "JavaWeb 基础路线", 1600, "传统 JSP/Tomcat 项目基础价", 10));
        rules.add(rule("RULE-BASE-SSM", "BASE_STACK", "SSM", "SSM 经典路线", 2200, "经典三层架构与后台管理", 20));
        rules.add(rule("RULE-BASE-SPRING", "BASE_STACK", "Spring Boot", "Spring Boot 单体路线", 2600, "启动部署更轻，适合标准答辩", 30));
        rules.add(rule("RULE-BASE-VUE", "BASE_STACK", "Vue", "前后端分离展示路线", 3200, "页面表现力和接口说明更完整", 40));
        rules.add(rule("RULE-STYLE-DARK", "STYLE", "暗色", "暗色高级视觉", 500, "黑金/霓虹后台视觉升级", 50));
        rules.add(rule("RULE-STYLE-TECH", "STYLE", "科技", "科技数据视觉", 500, "数据大屏和动态指标氛围", 60));
        rules.add(rule("RULE-STYLE-MOBILE", "STYLE", "移动端", "移动端轻应用", 400, "移动端卡片和触控布局", 70));
        rules.add(rule("RULE-MODULE", "EXTRA_MODULE", "", "超出模块单价", 300, "超过 4 个模块后的单模块评估", 80));
        rules.add(rule("RULE-MATERIAL", "EXTRA_MATERIAL", "", "超出材料单价", 200, "超过 3 项材料后的单项评估", 90));
        rules.add(rule("RULE-URGENT", "URGENT", "7", "7 天内加急", 800, "短工期排期和沟通成本", 100));
        return rules;
    }

    private QuoteRule rule(String id, String type, String keyword, String label, int amount, String description, int sortOrder) {
        QuoteRule rule = new QuoteRule();
        rule.setId(id);
        rule.setRuleType(type);
        rule.setMatchKeyword(keyword);
        rule.setLabel(label);
        rule.setAmount(BigDecimal.valueOf(amount));
        rule.setDescription(description);
        rule.setSortOrder(sortOrder);
        rule.setUpdatedAt(LocalDateTime.now());
        return rule;
    }

    private boolean contains(String source, String keyword) {
        return source != null && keyword != null && !keyword.isBlank() && source.contains(keyword);
    }

    private BigDecimal parseMoney(String value, BigDecimal fallback) {
        try {
            BigDecimal parsed = value == null ? fallback : new BigDecimal(value.trim());
            if (parsed == null) {
                return BigDecimal.ZERO;
            }
            if (parsed.compareTo(BigDecimal.ZERO) < 0) {
                return BigDecimal.ZERO;
            }
            if (parsed.compareTo(MAX_RULE_AMOUNT) > 0) {
                return MAX_RULE_AMOUNT;
            }
            return parsed.setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException exception) {
            return fallback == null ? BigDecimal.ZERO : fallback;
        }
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

    private String normalizeRuleType(String value, String fallback) {
        String type = cleanText(value, fallback, 32).toUpperCase();
        return RULE_TYPES.contains(type) ? type : "STYLE";
    }
}
