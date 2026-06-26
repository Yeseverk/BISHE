package com.bishe.platform.model;

import java.time.LocalDateTime;

public class ContentBlock {
    private String id;
    private String slot;
    private String title;
    private String subtitle;
    private String body;
    private String ctaLabel;
    private String ctaTarget;
    private String visualTag;
    private int sortOrder;
    private String status = "PUBLISHED";
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSlot() { return slot; }
    public void setSlot(String slot) { this.slot = slot; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSubtitle() { return subtitle; }
    public void setSubtitle(String subtitle) { this.subtitle = subtitle; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getCtaLabel() { return ctaLabel; }
    public void setCtaLabel(String ctaLabel) { this.ctaLabel = ctaLabel; }
    public String getCtaTarget() { return ctaTarget; }
    public void setCtaTarget(String ctaTarget) { this.ctaTarget = ctaTarget; }
    public String getVisualTag() { return visualTag; }
    public void setVisualTag(String visualTag) { this.visualTag = visualTag; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
