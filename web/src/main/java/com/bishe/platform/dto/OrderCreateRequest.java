package com.bishe.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class OrderCreateRequest {
    @NotBlank(message = "线索编号不能为空")
    @Size(max = 40, message = "线索编号过长")
    private String leadId;
    @NotBlank(message = "报价编号不能为空")
    @Size(max = 40, message = "报价编号过长")
    private String quoteId;

    public String getLeadId() { return leadId; }
    public void setLeadId(String leadId) { this.leadId = leadId; }
    public String getQuoteId() { return quoteId; }
    public void setQuoteId(String quoteId) { this.quoteId = quoteId; }
}
