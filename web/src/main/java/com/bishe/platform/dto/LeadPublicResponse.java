package com.bishe.platform.dto;

import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import java.time.LocalDateTime;

public class LeadPublicResponse {
    private String id;
    private String title;
    private String summary;
    private LeadStatus status;
    private String deadline;
    private String complexity;
    private int qualityScore;
    private String qualityLevel;
    private LocalDateTime createdAt;

    public static LeadPublicResponse from(Lead lead) {
        LeadPublicResponse response = new LeadPublicResponse();
        response.id = lead.getId();
        response.title = lead.getTitle();
        response.summary = lead.getSummary();
        response.status = lead.getStatus();
        response.deadline = lead.getDeadline();
        response.complexity = lead.getComplexity();
        response.qualityScore = lead.getQualityScore();
        response.qualityLevel = lead.getQualityLevel();
        response.createdAt = lead.getCreatedAt();
        return response;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public LeadStatus getStatus() { return status; }
    public void setStatus(LeadStatus status) { this.status = status; }
    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = complexity; }
    public int getQualityScore() { return qualityScore; }
    public void setQualityScore(int qualityScore) { this.qualityScore = qualityScore; }
    public String getQualityLevel() { return qualityLevel; }
    public void setQualityLevel(String qualityLevel) { this.qualityLevel = qualityLevel; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
