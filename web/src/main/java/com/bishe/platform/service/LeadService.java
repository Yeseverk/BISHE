package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.dto.LeadCreateRequest;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class LeadService {
    private final PlatformStore store;
    private final AuditService auditService;
    private final DistributedLockService lockService;

    public LeadService(PlatformStore store, AuditService auditService, DistributedLockService lockService) {
        this.store = store;
        this.auditService = auditService;
        this.lockService = lockService;
    }

    public Lead create(LeadCreateRequest request) {
        // 使用分布式锁保护线索创建
        return lockService.withLock("lead:create", () ->
            store.inTransaction(() -> createInTransaction(request))
        );
    }

    private Lead createInTransaction(LeadCreateRequest request) {
        List<Lead> leads = store.readLeads();
        Lead lead = new Lead();
        lead.setId(IdGenerator.next("LEAD"));
        lead.setProjectType(cleanText(request.getProjectType(), 60));
        lead.setVisualStyle(cleanText(request.getVisualStyle(), 60));
        lead.setTechStack(cleanText(request.getTechStack(), 100));
        lead.setModules(cleanList(request.getModules(), 8));
        lead.setDeliverables(cleanList(request.getDeliverables(), 7));
        if (lead.getModules().size() < 3) {
            throw new IllegalArgumentException("至少选择 3 个有效功能模块");
        }
        if (lead.getDeliverables().size() < 2) {
            throw new IllegalArgumentException("至少选择 2 个有效配套材料");
        }
        lead.setDeadline(defaultText(cleanText(request.getDeadline(), 30), "30天内"));
        lead.setBudgetIntent(defaultText(cleanText(request.getBudgetIntent(), 60), "先评估方案"));
        lead.setSchoolRequirement(defaultText(cleanText(request.getSchoolRequirement(), 800), "未填写"));
        lead.setContact(defaultText(cleanText(request.getContact(), 80), "未填写"));
        lead.setComplexity(complexity(lead));
        lead.setTitle(title(lead));
        lead.setSummary(summary(lead));
        lead.setRiskTags(riskTags(lead));
        lead.setQualityScore(qualityScore(lead));
        lead.setQualityLevel(qualityLevel(lead.getQualityScore()));
        lead.setInternalWorkOrder(internalWorkOrder(lead));
        lead.setStatus(LeadStatus.NEW);
        lead.setOwner("未分配");
        lead.setCreatedAt(LocalDateTime.now());
        lead.setUpdatedAt(LocalDateTime.now());
        leads.add(0, lead);
        store.writeLeads(leads);
        auditService.log("student", "CREATE_LEAD", "lead", lead.getId(), "提交方案评估：" + lead.getTitle());
        auditService.notify("admin", "NEW_LEAD", "新线索待跟进", lead.getProjectType() + " / " + lead.getTechStack(), "IMPORTANT");
        return lead;
    }

    public List<Lead> list() {
        return store.readLeads();
    }

    public Lead get(String id) {
        return store.readLeads().stream()
                .filter(lead -> lead.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new com.bishe.platform.common.NotFoundException("线索不存在"));
    }

    public Lead getById(String id) {
        return get(id);
    }

    public Lead updateStatus(String id, LeadStatus status) {
        return store.inTransaction(() -> updateStatusInTransaction(id, status));
    }

    private Lead updateStatusInTransaction(String id, LeadStatus status) {
        Lead lead = get(id);
        Long expectedVersion = lead.getVersion();
        store.updateLeadStatus(id, expectedVersion, status);
        auditService.log(AuditContext.currentActor(), "UPDATE_LEAD_STATUS", "lead", id, "线索状态更新为 " + status);
        // 重新读取更新后的线索
        return get(id);
    }

    public Lead appendLog(String id, String content) {
        // 使用分布式锁保护日志追加
        String lockKey = "lead:log:" + id;
        return lockService.withLock(lockKey, () ->
            store.inTransaction(() -> appendLogInTransaction(id, content))
        );
    }

    private Lead appendLogInTransaction(String id, String content) {
        String safeContent = PrivacySanitizer.maskSensitiveText(cleanText(content, 500));
        // 使用单实体追加，不再全表读改写
        store.appendLeadLog(id, safeContent);
        auditService.log(AuditContext.currentActor(), "APPEND_COMMUNICATION_LOG", "lead", id, safeContent);
        // 重新读取更新后的线索
        return get(id);
    }

    public Map<String, Object> options() {
        return Map.of(
                "projectTypes", List.of("校园二手交易平台", "宿舍报修管理系统", "在线考试管理系统", "图书借阅管理系统", "校园跑腿服务平台", "实验室设备预约系统"),
                "visualStyles", List.of("极简白色管理风", "学院蓝专业风", "科技数据风", "暗色高级风", "商务系统风", "移动端轻应用风"),
                "techStacks", List.of("JavaWeb + Servlet + JSP + Tomcat + MySQL", "SSM + JSP + Bootstrap + MySQL", "Spring Boot + Thymeleaf + MySQL", "Spring Boot + Vue2 + Element UI + MySQL", "Spring Boot + Vue3 + Element Plus + MySQL", "学校指定技术栈"),
                "modules", List.of("登录注册", "用户管理", "角色权限", "信息发布", "预约/订单管理", "审核管理", "评论留言", "文件上传", "公告通知", "搜索筛选", "统计报表", "导入导出"),
                "deliverables", List.of("源码结构说明", "数据库设计", "接口说明", "部署运行说明", "答辩演示梳理", "开题选题建议", "测试数据")
        );
    }

    private String title(Lead lead) {
        return "基于 " + techShort(lead.getTechStack()) + " 的" + lead.getProjectType() + "设计与实现";
    }

    private String summary(Lead lead) {
        return "项目采用 " + lead.getTechStack() + " 技术路线，围绕" + lead.getProjectType()
                + "场景，规划" + String.join("、", lead.getModules())
                + "等核心模块，并配套" + String.join("、", lead.getDeliverables())
                + "。整体风格为" + lead.getVisualStyle() + "，适合毕业设计演示、运行验收和答辩讲解。";
    }

    private String internalWorkOrder(Lead lead) {
        return String.join("\n",
                "内部需求单：" + lead.getTitle(),
                "",
                "项目方向：" + lead.getProjectType(),
                "视觉基调：" + lead.getVisualStyle(),
                "技术路线：" + lead.getTechStack(),
                "功能模块：" + String.join("、", lead.getModules()),
                "配套材料：" + String.join("、", lead.getDeliverables()),
                "截止时间：" + lead.getDeadline(),
                "预算意向：" + lead.getBudgetIntent(),
                "学校要求：" + lead.getSchoolRequirement(),
                "",
                "交付建议：",
                "1. 优先确认学校是否限制 Tomcat、JSP、SSM 或 Spring Boot。",
                "2. 功能模块控制在可答辩范围内，避免临时堆复杂功能。",
                "3. 数据库先按用户、角色、业务主表、状态流转、统计数据拆分。",
                "4. 页面按登录、首页、列表、表单、详情、统计报表整理。",
                "5. 答辩材料重点讲技术路线、系统角色、核心流程、数据库设计和部署运行。"
        );
    }

    private List<String> riskTags(Lead lead) {
        List<String> tags = new ArrayList<>();
        if (lead.getDeadline() != null && lead.getDeadline().contains("7")) {
            tags.add("工期紧急");
        }
        if (lead.getTechStack().contains("JavaWeb") || lead.getTechStack().contains("SSM")) {
            tags.add("传统技术栈");
        }
        if (lead.getTechStack().contains("Vue")) {
            tags.add("前后端分离");
        }
        if (lead.getModules().size() >= 7) {
            tags.add("模块较多");
        }
        if ("未填写".equals(lead.getContact())) {
            tags.add("联系方式缺失");
        }
        return tags;
    }

    private String complexity(Lead lead) {
        int score = lead.getModules().size() + lead.getDeliverables().size();
        if (lead.getTechStack().contains("Vue")) {
            score += 2;
        }
        if (score >= 14) {
            return "增强展示版";
        }
        if (score >= 10) {
            return "标准答辩版";
        }
        return "基础稳妥版";
    }

    private int qualityScore(Lead lead) {
        int score = 20;
        if (!"未填写".equals(lead.getContact())) {
            score += 24;
        }
        if (lead.getTechStack() != null && !lead.getTechStack().isBlank()) {
            score += 12;
        }
        if (lead.getSchoolRequirement() != null && lead.getSchoolRequirement().length() >= 20) {
            score += 16;
        }
        if (lead.getDeadline() != null && !lead.getDeadline().isBlank()) {
            score += 10;
        }
        if (lead.getBudgetIntent() != null && !"先评估方案".equals(lead.getBudgetIntent())) {
            score += 8;
        }
        if (lead.getModules().size() >= 3 && lead.getModules().size() <= 8) {
            score += 6;
        }
        if (lead.getDeliverables().size() >= 2) {
            score += 4;
        }
        return Math.min(100, score);
    }

    private String qualityLevel(int score) {
        if (score >= 85) {
            return "A";
        }
        if (score >= 70) {
            return "B";
        }
        if (score >= 50) {
            return "C";
        }
        return "D";
    }

    private String techShort(String stack) {
        if (stack == null) {
            return "Java";
        }
        if (stack.contains("JavaWeb")) {
            return "JavaWeb";
        }
        if (stack.contains("SSM")) {
            return "SSM";
        }
        if (stack.contains("Vue3")) {
            return "Spring Boot 和 Vue3";
        }
        if (stack.contains("Vue2")) {
            return "Spring Boot 和 Vue";
        }
        if (stack.contains("Spring Boot")) {
            return "Spring Boot";
        }
        return "Java";
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String cleanText(String value, int maxLength) {
        if (value == null) {
            return "";
        }
        String cleaned = value.trim().replaceAll("\\s+", " ");
        return cleaned.length() > maxLength ? cleaned.substring(0, maxLength) : cleaned;
    }

    private List<String> cleanList(List<String> values, int maxSize) {
        if (values == null) {
            return new ArrayList<>();
        }
        return values.stream()
                .map(value -> cleanText(value, 60))
                .filter(value -> !value.isBlank())
                .distinct()
                .limit(maxSize)
                .toList();
    }
}
