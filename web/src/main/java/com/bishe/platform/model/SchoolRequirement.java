package com.bishe.platform.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SchoolRequirement {
    private String id;
    private String scenario;
    private String matchKeyword;
    private String recommendedStack;
    private String recommendedPackage;
    private List<String> requiredMaterials = new ArrayList<>();
    private List<String> riskWarnings = new ArrayList<>();
    private String replyScript;
    private int sortOrder;
    private String status = "ACTIVE";
    private LocalDateTime updatedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getScenario() { return scenario; }
    public void setScenario(String scenario) { this.scenario = scenario; }
    public String getMatchKeyword() { return matchKeyword; }
    public void setMatchKeyword(String matchKeyword) { this.matchKeyword = matchKeyword; }
    public String getRecommendedStack() { return recommendedStack; }
    public void setRecommendedStack(String recommendedStack) { this.recommendedStack = recommendedStack; }
    public String getRecommendedPackage() { return recommendedPackage; }
    public void setRecommendedPackage(String recommendedPackage) { this.recommendedPackage = recommendedPackage; }
    public List<String> getRequiredMaterials() { return requiredMaterials; }
    public void setRequiredMaterials(List<String> requiredMaterials) { this.requiredMaterials = requiredMaterials; }
    public List<String> getRiskWarnings() { return riskWarnings; }
    public void setRiskWarnings(List<String> riskWarnings) { this.riskWarnings = riskWarnings; }
    public String getReplyScript() { return replyScript; }
    public void setReplyScript(String replyScript) { this.replyScript = replyScript; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
