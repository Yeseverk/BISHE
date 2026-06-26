package com.bishe.platform.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 生产验证码发送器兜底失败实现。
 *
 * 未配置 app.sms.provider 或显式配置 placeholder 时注册此实现，
 * 并由 ProductionConfigValidator 在启动期阻断。当前内置生产发送器
 * 是 WebhookVerificationCodeSender，配置 app.sms.provider=webhook。
 */
@Component
@Profile("production")
@ConditionalOnExpression("!'${app.sms.provider:}'.equalsIgnoreCase('webhook')")
public class ProductionVerificationCodeSender implements VerificationCodeSender {
    private static final Logger log = LoggerFactory.getLogger(ProductionVerificationCodeSender.class);

    @Override
    public boolean send(String contact, String code) {
        log.error("生产环境验证码发送器未配置！");
        log.error("请设置 app.sms.provider 并提供真实短信服务商实现");
        throw new UnsupportedOperationException(
                "生产环境必须配置真实短信服务商。" +
                        "请设置 BISHE_SMS_PROVIDER 环境变量并实现对应的 VerificationCodeSender"
        );
    }

    @Override
    public String getType() {
        return "placeholder-production";
    }
}
