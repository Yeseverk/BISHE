package com.bishe.platform.service;

import com.bishe.platform.model.AfterSalesTicket;
import com.bishe.platform.model.DeliverableFile;
import com.bishe.platform.model.Lead;
import com.bishe.platform.model.Payment;
import com.bishe.platform.model.PaymentStatus;
import com.bishe.platform.model.Quote;
import com.bishe.platform.model.Refund;
import com.bishe.platform.model.ServiceOrder;
import com.bishe.platform.model.StudentAccount;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class DataIntegrityService {
    private final PlatformStore store;

    public DataIntegrityService(PlatformStore store) {
        this.store = store;
    }

    public synchronized Map<String, Object> inspect() {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();

        List<Lead> leads = store.readLeads();
        List<Quote> quotes = store.readQuotes();
        List<ServiceOrder> orders = store.readOrders();
        List<Payment> payments = store.readPayments();
        List<Refund> refunds = store.readRefunds();
        List<DeliverableFile> deliverables = store.readDeliverables();
        List<AfterSalesTicket> tickets = store.readTickets();
        List<StudentAccount> accounts = store.readStudentAccounts();

        Set<String> leadIds = ids("lead", leads.stream().map(Lead::getId).toList(), errors);
        Set<String> quoteIds = ids("quote", quotes.stream().map(Quote::getId).toList(), errors);
        Set<String> orderIds = ids("order", orders.stream().map(ServiceOrder::getId).toList(), errors);
        ids("payment", payments.stream().map(Payment::getId).toList(), errors);
        ids("refund", refunds.stream().map(Refund::getId).toList(), errors);
        ids("deliverable", deliverables.stream().map(DeliverableFile::getId).toList(), errors);
        ids("ticket", tickets.stream().map(AfterSalesTicket::getId).toList(), errors);
        ids("student-account", accounts.stream().map(StudentAccount::getId).toList(), errors);
        ids("student-token", accounts.stream().map(this::studentTokenIdentity).toList(), errors);

        for (Quote quote : quotes) {
            if (!leadIds.contains(quote.getLeadId())) {
                errors.add("报价缺少关联线索：" + quote.getId() + " -> " + quote.getLeadId());
            }
            BigDecimal expectedTotal = money(quote.getBaseAmount())
                    .add(money(quote.getModuleAmount()))
                    .add(money(quote.getStyleAmount()))
                    .add(money(quote.getMaterialAmount()))
                    .add(money(quote.getUrgentAmount()));
            if (money(quote.getTotalAmount()).compareTo(expectedTotal) != 0) {
                errors.add("报价总价与分项不一致：" + quote.getId());
            }
            if (money(quote.getDepositAmount()).add(money(quote.getFinalAmount())).compareTo(money(quote.getTotalAmount())) != 0) {
                errors.add("报价订金与尾款合计不等于总价：" + quote.getId());
            }
        }

        Map<String, BigDecimal> paidByOrder = new LinkedHashMap<>();
        for (Payment payment : payments) {
            if (!orderIds.contains(payment.getOrderId())) {
                errors.add("支付单缺少关联订单：" + payment.getId() + " -> " + payment.getOrderId());
            }
            if (payment.getStatus() == PaymentStatus.PAID) {
                paidByOrder.merge(payment.getOrderId(), money(payment.getAmount()), BigDecimal::add);
                if (isBlank(payment.getTransactionNo())) {
                    warnings.add("已支付单缺少交易号：" + payment.getId());
                }
            }
        }

        for (ServiceOrder order : orders) {
            if (!leadIds.contains(order.getLeadId())) {
                errors.add("订单缺少关联线索：" + order.getId() + " -> " + order.getLeadId());
            }
            if (!quoteIds.contains(order.getQuoteId())) {
                errors.add("订单缺少关联报价：" + order.getId() + " -> " + order.getQuoteId());
            }
            BigDecimal paidAmount = money(order.getPaidAmount());
            BigDecimal unpaidAmount = money(order.getUnpaidAmount());
            BigDecimal totalAmount = money(order.getTotalAmount());
            if (paidAmount.add(unpaidAmount).compareTo(totalAmount) != 0) {
                errors.add("订单已付与待付合计不等于总价：" + order.getId());
            }
            if (paidAmount.compareTo(totalAmount) > 0) {
                errors.add("订单已付金额超过总价：" + order.getId());
            }
            BigDecimal paidFromPayments = paidByOrder.getOrDefault(order.getId(), BigDecimal.ZERO);
            if (paidAmount.compareTo(paidFromPayments) != 0) {
                warnings.add("订单已付金额与支付流水合计不一致：" + order.getId());
            }
        }

        for (Refund refund : refunds) {
            if (!orderIds.contains(refund.getOrderId())) {
                errors.add("退款缺少关联订单：" + refund.getId() + " -> " + refund.getOrderId());
            }
            Payment payment = payments.stream()
                    .filter(item -> refund.getPaymentId() != null && refund.getPaymentId().equals(item.getId()))
                    .findFirst()
                    .orElse(null);
            if (payment == null) {
                errors.add("退款缺少关联支付单：" + refund.getId() + " -> " + refund.getPaymentId());
                continue;
            }
            if (!refund.getOrderId().equals(payment.getOrderId())) {
                errors.add("退款订单与支付单订单不一致：" + refund.getId());
            }
            if (money(refund.getApprovedAmount()).compareTo(money(refund.getRequestAmount())) > 0) {
                errors.add("退款审批金额超过申请金额：" + refund.getId());
            }
            if (payment.getStatus() != PaymentStatus.PAID) {
                if ("REJECTED".equals(refund.getStatus())) {
                    warnings.add("已拒绝退款关联了未支付成功的支付单：" + refund.getId());
                } else {
                    errors.add("退款关联了未支付成功的支付单：" + refund.getId());
                }
            }
        }

        for (DeliverableFile file : deliverables) {
            if (!orderIds.contains(file.getOrderId())) {
                errors.add("交付文件缺少关联订单：" + file.getId() + " -> " + file.getOrderId());
            }
        }

        for (AfterSalesTicket ticket : tickets) {
            if (!orderIds.contains(ticket.getOrderId())) {
                errors.add("售后工单缺少关联订单：" + ticket.getId() + " -> " + ticket.getOrderId());
            }
            if ("RESOLVED".equals(ticket.getStatus()) && ticket.getResolvedAt() == null) {
                warnings.add("已解决工单缺少解决时间：" + ticket.getId());
            }
        }

        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("leads", leads.size());
        counts.put("quotes", quotes.size());
        counts.put("orders", orders.size());
        counts.put("payments", payments.size());
        counts.put("refunds", refunds.size());
        counts.put("deliverables", deliverables.size());
        counts.put("tickets", tickets.size());
        counts.put("studentAccounts", accounts.size());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("status", errors.isEmpty() ? (warnings.isEmpty() ? "HEALTHY" : "WARN") : "CRITICAL");
        result.put("checkedAt", LocalDateTime.now());
        result.put("counts", counts);
        result.put("errors", errors);
        result.put("warnings", warnings);
        result.put("errorCount", errors.size());
        result.put("warningCount", warnings.size());
        return result;
    }

    private Set<String> ids(String label, List<String> values, List<String> errors) {
        Set<String> unique = new HashSet<>();
        for (String value : values) {
            if (isBlank(value)) {
                errors.add(label + " 存在空 ID");
                continue;
            }
            if (!unique.add(value)) {
                errors.add(label + " ID 重复：" + value);
            }
        }
        return unique;
    }

    private BigDecimal money(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String studentTokenIdentity(StudentAccount account) {
        if (account.getTokenHash() != null && !account.getTokenHash().isBlank()) {
            return account.getTokenHash();
        }
        return account.getToken();
    }
}
