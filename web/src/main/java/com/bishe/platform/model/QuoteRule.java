package com.bishe.platform.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class QuoteRule {
    private String id;
    private String ruleType;
    private String matchKeyword;
    private String label;
    private BigDecimal amount = BigDecimal.ZERO;
    private String description;
    private int sortOrder;
    private boolean enabled = true;
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getRuleType() { return ruleType; }
    public void setRuleType(String ruleType) { this.ruleType = ruleType; }
    public String getMatchKeyword() { return matchKeyword; }
    public void setMatchKeyword(String matchKeyword) { this.matchKeyword = matchKeyword; }
    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
