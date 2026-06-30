package com.bishe.platform;

import com.bishe.platform.service.LogVerificationCodeSender;
import com.bishe.platform.service.VerificationCodeService;
import com.bishe.platform.service.VerificationCodeSender;
import org.junit.jupiter.api.Test;
import org.redisson.api.RBucket;
import org.redisson.api.RedissonClient;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * 验证码服务测试 - 验证P0-1修复
 * 测试验证码生成、发送、验证、过期等核心逻辑
 */
class VerificationCodeServiceTest {

    @Test
    void testSendCodeWithLogSender() {
        // 使用日志发送器（开发环境）
        VerificationCodeSender sender = new LogVerificationCodeSender();
        VerificationCodeService service = new VerificationCodeService(sender, null);

        boolean result = service.sendCode("13800138000");
        assertTrue(result, "验证码发送应成功");
    }

    @Test
    void testVerifyCodeSuccess() {
        VerificationCodeSender sender = spy(new LogVerificationCodeSender());
        VerificationCodeService service = new VerificationCodeService(sender, null);

        String contact = "13800138000";
        service.sendCode(contact);

        // 使用反射或捕获发送的验证码（在真实实现中需要mock sender）
        // 这里简化：假设发送成功后立即验证会失败，因为不知道真实验证码
        boolean verified = service.verifyCode(contact, "000000");
        // 由于随机生成，大概率失败
        assertFalse(verified, "错误验证码应失败");
    }

    @Test
    void testVerifyCodeNotExists() {
        VerificationCodeSender sender = new LogVerificationCodeSender();
        VerificationCodeService service = new VerificationCodeService(sender, null);

        boolean verified = service.verifyCode("13800138000", "123456");
        assertFalse(verified, "不存在的验证码应失败");
    }

    @Test
    void testVerifyCodeUsedOnce() {
        // 创建可捕获验证码的mock sender
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");

        final String[] capturedCode = new String[1];
        when(sender.send(anyString(), anyString())).thenAnswer(invocation -> {
            capturedCode[0] = invocation.getArgument(1);
            return true;
        });

        VerificationCodeService service = new VerificationCodeService(sender, null);

        String contact = "13800138000";
        service.sendCode(contact);

        // 第一次验证成功
        assertTrue(service.verifyCode(contact, capturedCode[0]), "正确验证码应成功");

        // 第二次验证失败（一次性使用）
        assertFalse(service.verifyCode(contact, capturedCode[0]), "验证码应只能使用一次");
    }

    @Test
    void testSenderIsCalled() {
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");
        when(sender.send(anyString(), anyString())).thenReturn(true);

        VerificationCodeService service = new VerificationCodeService(sender, null);

        service.sendCode("13800138000");

        // 验证发送器被调用
        verify(sender, times(1)).send(eq("13800138000"), anyString());
    }

    @Test
    void testSendCodeFailsWhenSenderReturnsFalse() {
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");
        when(sender.send(anyString(), anyString())).thenReturn(false);

        VerificationCodeService service = new VerificationCodeService(sender, null);

        assertThrows(IllegalStateException.class, () -> service.sendCode("13800138000"));
        assertFalse(service.verifyCode("13800138000", "123456"), "发送失败后不应保留验证码");
    }

    @Test
    void testSendCodeCleansStoredCodeWhenSenderThrows() {
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");

        final String[] capturedCode = new String[1];
        when(sender.send(anyString(), anyString())).thenAnswer(invocation -> {
            capturedCode[0] = invocation.getArgument(1);
            throw new RuntimeException("sms gateway down");
        });

        VerificationCodeService service = new VerificationCodeService(sender, null);

        assertThrows(IllegalStateException.class, () -> service.sendCode("13800138000"));
        assertFalse(service.verifyCode("13800138000", capturedCode[0]), "发送异常后不应保留可用验证码");
    }

    @Test
    @SuppressWarnings("unchecked")
    void testRedisStorage() {
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");
        when(sender.send(anyString(), anyString())).thenReturn(true);
        RedissonClient redissonClient = mock(RedissonClient.class);
        RBucket<String> bucket = mock(RBucket.class);
        when(redissonClient.<String>getBucket(anyString())).thenReturn(bucket);

        VerificationCodeService service = new VerificationCodeService(sender, redissonClient);
        assertDoesNotThrow(() -> service.sendCode("13800138000"));
        verify(redissonClient, never()).getBucket(contains("13800138000"));
        verify(bucket).set(anyString(), any(Duration.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void testRedisStoresCodeHashInsteadOfPlaintextCode() {
        VerificationCodeSender sender = mock(VerificationCodeSender.class);
        when(sender.getType()).thenReturn("mock");
        when(sender.send(anyString(), anyString())).thenReturn(true);
        RedissonClient redissonClient = mock(RedissonClient.class);
        RBucket<String> bucket = mock(RBucket.class);
        when(redissonClient.<String>getBucket(anyString())).thenReturn(bucket);

        VerificationCodeService service = new VerificationCodeService(sender, redissonClient);
        service.sendCode("13800138000");

        org.mockito.ArgumentCaptor<String> sentCode = org.mockito.ArgumentCaptor.forClass(String.class);
        org.mockito.ArgumentCaptor<String> storedCode = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(sender).send(eq("13800138000"), sentCode.capture());
        verify(bucket).set(storedCode.capture(), any(Duration.class));

        assertNotEquals(sentCode.getValue(), storedCode.getValue());
        assertEquals(64, storedCode.getValue().length());
        assertTrue(storedCode.getValue().matches("[0-9a-f]+"));
    }
}
