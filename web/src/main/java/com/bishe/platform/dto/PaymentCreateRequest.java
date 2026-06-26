package com.bishe.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class PaymentCreateRequest {
    @NotBlank(message = "订单编号不能为空")
    @Size(max = 40, message = "订单编号过长")
    private String orderId;
    @NotBlank(message = "支付类型不能为空")
    @Size(max = 40, message = "支付类型过长")
    private String paymentType;
    @Size(max = 20, message = "支付渠道过长")
    private String channel = "WECHAT";
    @Size(max = 80, message = "幂等请求号过长")
    private String clientRequestId;
    @NotNull(message = "支付金额不能为空")
    @DecimalMin(value = "0.01", message = "支付金额必须大于 0")
    @DecimalMax(value = "99999.00", message = "支付金额超出允许范围")
    @Digits(integer = 5, fraction = 2, message = "支付金额最多 5 位整数和 2 位小数")
    private BigDecimal amount;

    public String getOrderId() { return orderId; }
    public void setOrderId(String orderId) { this.orderId = orderId; }
    public String getPaymentType() { return paymentType; }
    public void setPaymentType(String paymentType) { this.paymentType = paymentType; }
    public String getChannel() { return channel; }
    public void setChannel(String channel) { this.channel = channel; }
    public String getClientRequestId() { return clientRequestId; }
    public void setClientRequestId(String clientRequestId) { this.clientRequestId = clientRequestId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
}
