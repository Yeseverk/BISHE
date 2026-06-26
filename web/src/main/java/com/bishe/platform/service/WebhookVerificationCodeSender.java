package com.bishe.platform.service;

import com.bishe.platform.config.AppProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;

@Component
@Profile("production")
@ConditionalOnExpression("'${app.sms.provider:}'.equalsIgnoreCase('webhook')")
public class WebhookVerificationCodeSender implements VerificationCodeSender {
    private static final Logger log = LoggerFactory.getLogger(WebhookVerificationCodeSender.class);

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public WebhookVerificationCodeSender(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public boolean send(String contact, String code) {
        try {
            String body = objectMapper.writeValueAsString(Map.of(
                    "contact", contact,
                    "code", code,
                    "scene", "student-login"
            ));
            String signature = hmacSha256(properties.getSms().getWebhookSecret(), body);
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getSms().getWebhookUrl()))
                    .timeout(Duration.ofSeconds(8))
                    .header("Content-Type", "application/json")
                    .header("X-Bishe-Signature", signature)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
            if (!ok) {
                log.error("验证码 webhook 发送失败: contact={}, status={}",
                        PrivacySanitizer.maskContact(contact), response.statusCode());
            }
            return ok;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("验证码 webhook 发送被中断", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("验证码 webhook 发送失败", exception);
        }
    }

    @Override
    public String getType() {
        return "webhook";
    }

    private String hmacSha256(String secret, String body) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("验证码 webhook 签名计算失败", exception);
        }
    }
}
