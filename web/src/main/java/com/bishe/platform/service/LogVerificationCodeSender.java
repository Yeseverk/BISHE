package com.bishe.platform.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * 日志验证码发送器（仅用于开发环境）
 * 生产环境禁止使用此实现
 */
@Component
@Profile("!production")
public class LogVerificationCodeSender implements VerificationCodeSender {
    private static final Logger log = LoggerFactory.getLogger(LogVerificationCodeSender.class);

    @Override
    public boolean send(String contact, String code) {
        log.warn("==============================================");
        log.warn("【开发环境】验证码发送");
        log.warn("联系方式: {}", PrivacySanitizer.maskContact(contact));
        log.warn("验证码: {}", PrivacySanitizer.maskVerificationCode(code));
        log.warn("==============================================");
        return true;
    }

    @Override
    public String getType() {
        return "log";
    }
}
