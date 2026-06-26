package com.bishe.platform.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ProjectTemplate {
    private String id;
    private String templateName;
    private String projectType;
    private String techStack;
    private List<String> defaultModules = new ArrayList<>();
    private String databaseTemplate;
    private String pageTemplate;
    private String deliveryTemplate;
    private String status = "ACTIVE";
    private LocalDateTime createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public String getProjectType() { return projectType; }
    public void setProjectType(String projectType) { this.projectType = projectType; }
    public String getTechStack() { return techStack; }
    public void setTechStack(String techStack) { this.techStack = techStack; }
    public List<String> getDefaultModules() { return defaultModules; }
    public void setDefaultModules(List<String> defaultModules) { this.defaultModules = defaultModules; }
    public String getDatabaseTemplate() { return databaseTemplate; }
    public void setDatabaseTemplate(String databaseTemplate) { this.databaseTemplate = databaseTemplate; }
    public String getPageTemplate() { return pageTemplate; }
    public void setPageTemplate(String pageTemplate) { this.pageTemplate = pageTemplate; }
    public String getDeliveryTemplate() { return deliveryTemplate; }
    public void setDeliveryTemplate(String deliveryTemplate) { this.deliveryTemplate = deliveryTemplate; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
