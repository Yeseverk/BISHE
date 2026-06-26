package com.bishe.platform.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Lead {
    private String id;
    private String title;
    private String summary;
    private String projectType;
    private String visualStyle;
    private String techStack;
    private List<String> modules = new ArrayList<>();
    private List<String> deliverables = new ArrayList<>();
    private String deadline;
    private String budgetIntent;
    private String schoolRequirement;
    private String contact;
    private String complexity;
    private int qualityScore;
    private String qualityLevel;
    private LeadStatus status = LeadStatus.NEW;
    private String owner;
    private String internalWorkOrder;
    private List<String> riskTags = new ArrayList<>();
    private List<String> communicationLogs = new ArrayList<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public String getProjectType() { return projectType; }
    public void setProjectType(String projectType) { this.projectType = projectType; }
    public String getVisualStyle() { return visualStyle; }
    public void setVisualStyle(String visualStyle) { this.visualStyle = visualStyle; }
    public String getTechStack() { return techStack; }
    public void setTechStack(String techStack) { this.techStack = techStack; }
    public List<String> getModules() { return modules; }
    public void setModules(List<String> modules) { this.modules = modules; }
    public List<String> getDeliverables() { return deliverables; }
    public void setDeliverables(List<String> deliverables) { this.deliverables = deliverables; }
    public String getDeadline() { return deadline; }
    public void setDeadline(String deadline) { this.deadline = deadline; }
    public String getBudgetIntent() { return budgetIntent; }
    public void setBudgetIntent(String budgetIntent) { this.budgetIntent = budgetIntent; }
    public String getSchoolRequirement() { return schoolRequirement; }
    public void setSchoolRequirement(String schoolRequirement) { this.schoolRequirement = schoolRequirement; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getComplexity() { return complexity; }
    public void setComplexity(String complexity) { this.complexity = complexity; }
    public int getQualityScore() { return qualityScore; }
    public void setQualityScore(int qualityScore) { this.qualityScore = qualityScore; }
    public String getQualityLevel() { return qualityLevel; }
    public void setQualityLevel(String qualityLevel) { this.qualityLevel = qualityLevel; }
    public LeadStatus getStatus() { return status; }
    public void setStatus(LeadStatus status) { this.status = status; }
    public String getOwner() { return owner; }
    public void setOwner(String owner) { this.owner = owner; }
    public String getInternalWorkOrder() { return internalWorkOrder; }
    public void setInternalWorkOrder(String internalWorkOrder) { this.internalWorkOrder = internalWorkOrder; }
    public List<String> getRiskTags() { return riskTags; }
    public void setRiskTags(List<String> riskTags) { this.riskTags = riskTags; }
    public List<String> getCommunicationLogs() { return communicationLogs; }
    public void setCommunicationLogs(List<String> communicationLogs) { this.communicationLogs = communicationLogs; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
}
