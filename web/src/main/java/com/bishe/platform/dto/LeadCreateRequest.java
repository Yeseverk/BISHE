package com.bishe.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;

public class LeadCreateRequest {
    @NotBlank(message = "请选择项目品类")
    @Size(max = 60, message = "项目品类不能超过 60 个字符")
    private String projectType;
    @NotBlank(message = "请选择视觉风格")
    @Size(max = 60, message = "视觉风格不能超过 60 个字符")
    private String visualStyle;
    @NotBlank(message = "请选择技术路线")
    @Size(max = 100, message = "技术路线不能超过 100 个字符")
    private String techStack;
    @NotNull(message = "至少选择 3 个功能模块")
    @Size(min = 3, message = "至少选择 3 个功能模块")
    private List<String> modules = new ArrayList<>();
    @NotNull(message = "至少选择 2 个配套材料")
    @Size(min = 2, message = "至少选择 2 个配套材料")
    private List<String> deliverables = new ArrayList<>();
    @Size(max = 30, message = "截止时间不能超过 30 个字符")
    private String deadline;
    @Size(max = 60, message = "预算意向不能超过 60 个字符")
    private String budgetIntent;
    @Size(max = 800, message = "学校要求不能超过 800 个字符")
    private String schoolRequirement;
    @Size(max = 80, message = "联系方式不能超过 80 个字符")
    private String contact;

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
}
