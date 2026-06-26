package com.bishe.platform.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ServicePackage {
    private String id;
    private String name;
    private String badge;
    private String targetUser;
    private String description;
    private BigDecimal anchorPrice = BigDecimal.ZERO;
    private BigDecimal depositRate = BigDecimal.ZERO;
    private List<String> includedItems = new ArrayList<>();
    private List<String> boundaries = new ArrayList<>();
    private String visualLevel;
    private String deliveryCycle;
    private int sortOrder;
    private String status = "ACTIVE";
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
    public String getTargetUser() { return targetUser; }
    public void setTargetUser(String targetUser) { this.targetUser = targetUser; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getAnchorPrice() { return anchorPrice; }
    public void setAnchorPrice(BigDecimal anchorPrice) { this.anchorPrice = anchorPrice; }
    public BigDecimal getDepositRate() { return depositRate; }
    public void setDepositRate(BigDecimal depositRate) { this.depositRate = depositRate; }
    public List<String> getIncludedItems() { return includedItems; }
    public void setIncludedItems(List<String> includedItems) { this.includedItems = includedItems; }
    public List<String> getBoundaries() { return boundaries; }
    public void setBoundaries(List<String> boundaries) { this.boundaries = boundaries; }
    public String getVisualLevel() { return visualLevel; }
    public void setVisualLevel(String visualLevel) { this.visualLevel = visualLevel; }
    public String getDeliveryCycle() { return deliveryCycle; }
    public void setDeliveryCycle(String deliveryCycle) { this.deliveryCycle = deliveryCycle; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
