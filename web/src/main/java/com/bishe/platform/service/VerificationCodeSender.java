package com.bishe.platform.service;

/**
 * 验证码发送接口
 * 生产环境必须提供实现（如阿里云短信、腾讯云短信等）
 */
public interface VerificationCodeSender {
    /**
     * 发送验证码到指定联系方式
     *
     * @param contact 联系方式（手机号或邮箱）
     * @param code    验证码
     * @return 发送结果，成功返回true
     */
    boolean send(String contact, String code);

    /**
     * 获取发送器类型
     *
     * @return 发送器类型标识，如 "aliyun-sms", "console", "log"
     */
    String getType();
}
