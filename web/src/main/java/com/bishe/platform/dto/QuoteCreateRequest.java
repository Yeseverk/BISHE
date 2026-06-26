package com.bishe.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class QuoteCreateRequest {
    @NotBlank(message = "线索编号不能为空")
    @Size(max = 40, message = "线索编号过长")
    private String leadId;
    @Size(max = 40, message = "套餐类型过长")
    private String packageType;

    public String getLeadId() { return leadId; }
    public void setLeadId(String leadId) { this.leadId = leadId; }
    public String getPackageType() { return packageType; }
    public void setPackageType(String packageType) { this.packageType = packageType; }
}
