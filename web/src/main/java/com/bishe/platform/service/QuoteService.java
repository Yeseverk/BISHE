package com.bishe.platform.service;

import com.bishe.platform.common.AuditContext;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.LeadStatus;
import com.bishe.platform.model.Quote;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class QuoteService {
    private final PlatformStore store;
    private final LeadService leadService;
    private final AuditService auditService;
    private final QuoteRuleService quoteRuleService;
    private final DistributedLockService lockService;

    public QuoteService(PlatformStore store, LeadService leadService, AuditService auditService,
                       QuoteRuleService quoteRuleService, DistributedLockService lockService) {
        this.store = store;
        this.leadService = leadService;
        this.auditService = auditService;
        this.quoteRuleService = quoteRuleService;
        this.lockService = lockService;
    }

    public Quote create(String leadId, String packageType) {
        // 使用分布式锁保护报价创建
        String lockKey = "quote:create:" + leadId;
        return lockService.withLock(lockKey, () ->
            store.inTransaction(() -> createInTransaction(leadId, packageType))
        );
    }

    private Quote createInTransaction(String leadId, String packageType) {
        Lead lead = leadService.get(leadId);
        Quote quote = new Quote();
        quote.setId(IdGenerator.next("QUOTE"));
        quote.setLeadId(leadId);
        quote.setPackageType(packageType == null || packageType.isBlank() ? lead.getComplexity() : packageType);

        BigDecimal base = quoteRuleService.baseAmount(lead);
        BigDecimal module = quoteRuleService.moduleAmount(lead);
        BigDecimal style = quoteRuleService.styleAmount(lead);
        BigDecimal material = quoteRuleService.materialAmount(lead);
        BigDecimal urgent = quoteRuleService.urgentAmount(lead);
        BigDecimal total = base.add(module).add(style).add(material).add(urgent);
        BigDecimal deposit = total.multiply(BigDecimal.valueOf(0.35)).setScale(0, RoundingMode.HALF_UP);

        quote.setBaseAmount(base);
        quote.setModuleAmount(module);
        quote.setStyleAmount(style);
        quote.setMaterialAmount(material);
        quote.setUrgentAmount(urgent);
        quote.setTotalAmount(total);
        quote.setDepositAmount(deposit);
        quote.setFinalAmount(total.subtract(deposit));
        quote.setScopeItems(scopeItems(lead));
        quote.setPricingNotes(quoteRuleService.matchedRuleLabels(lead));
        quote.setCreatedAt(LocalDateTime.now());

        List<Quote> quotes = store.readQuotes();
        quotes.add(0, quote);
        store.writeQuotes(quotes);
        leadService.updateStatus(leadId, LeadStatus.QUOTED);
        auditService.log(AuditContext.currentActor(), "CREATE_QUOTE", "quote", quote.getId(), "生成报价，总价 " + quote.getTotalAmount());
        auditService.notify("admin", "QUOTE_CREATED", "报价已生成", lead.getTitle() + " / " + quote.getTotalAmount(), "INFO");
        return quote;
    }

    public List<Quote> list() {
        return store.readQuotes();
    }

    public Quote get(String id) {
        return store.readQuotes().stream()
                .filter(quote -> quote.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("报价不存在"));
    }

    private List<String> scopeItems(Lead lead) {
        List<String> items = new ArrayList<>();
        items.add("技术路线：" + lead.getTechStack());
        items.add("功能模块：" + String.join("、", lead.getModules()));
        items.add("配套材料：" + String.join("、", lead.getDeliverables()));
        items.add("交付边界：需求确认后新增模块需重新评估");
        items.add("售后范围：基础运行问题和部署说明支持");
        return items;
    }
}
