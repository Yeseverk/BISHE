package com.bishe.platform.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Quote {
    private String id;
    private String leadId;
    private String packageType;
    private BigDecimal baseAmount = BigDecimal.ZERO;
    private BigDecimal moduleAmount = BigDecimal.ZERO;
    private BigDecimal styleAmount = BigDecimal.ZERO;
    private BigDecimal materialAmount = BigDecimal.ZERO;
    private BigDecimal urgentAmount = BigDecimal.ZERO;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private BigDecimal depositAmount = BigDecimal.ZERO;
    private BigDecimal finalAmount = BigDecimal.ZERO;
    private List<String> scopeItems = new ArrayList<>();
    private List<String> pricingNotes = new ArrayList<>();
    private String status = "ACTIVE";
    private LocalDateTime createdAt;
    private long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getLeadId() { return leadId; }
    public void setLeadId(String leadId) { this.leadId = leadId; }
    public String getPackageType() { return packageType; }
    public void setPackageType(String packageType) { this.packageType = packageType; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getModuleAmount() { return moduleAmount; }
    public void setModuleAmount(BigDecimal moduleAmount) { this.moduleAmount = moduleAmount; }
    public BigDecimal getStyleAmount() { return styleAmount; }
    public void setStyleAmount(BigDecimal styleAmount) { this.styleAmount = styleAmount; }
    public BigDecimal getMaterialAmount() { return materialAmount; }
    public void setMaterialAmount(BigDecimal materialAmount) { this.materialAmount = materialAmount; }
    public BigDecimal getUrgentAmount() { return urgentAmount; }
    public void setUrgentAmount(BigDecimal urgentAmount) { this.urgentAmount = urgentAmount; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getDepositAmount() { return depositAmount; }
    public void setDepositAmount(BigDecimal depositAmount) { this.depositAmount = depositAmount; }
    public BigDecimal getFinalAmount() { return finalAmount; }
    public void setFinalAmount(BigDecimal finalAmount) { this.finalAmount = finalAmount; }
    public List<String> getScopeItems() { return scopeItems; }
    public void setScopeItems(List<String> scopeItems) { this.scopeItems = scopeItems; }
    public List<String> getPricingNotes() { return pricingNotes; }
    public void setPricingNotes(List<String> pricingNotes) { this.pricingNotes = pricingNotes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
}
