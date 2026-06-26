package com.bishe.platform.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private String dataDir = "./data";
    private String persistenceMode = "json";
    private String databaseUrl = "";
    private String databaseUsername = "";
    private String databasePassword = "";
    private String adminToken = "";
    private String paymentCallbackSecret = "";
    private long maxRequestBytes = 1_048_576;
    private int auditLogLimit = 1000;
    private int notificationLimit = 1000;
    private int trafficEventLimit = 1000;
    private boolean rateLimitEnabled = true;
    private int rateLimitWindowSeconds = 60;
    private int publicWriteRateLimit = 120;
    private int adminWriteRateLimit = 300;
    private int readRateLimit = 600;
    private String corsAllowedOrigins = "http://localhost:5200";
    private boolean trustProxyHeaders = false;
    private String fieldEncryptionKey = "";  // 生产环境必须配置，用FieldEncryption.generateKey()生成
    private Redis redis = new Redis();
    private Sms sms = new Sms();

    public static class Redis {
        private boolean enabled = false;
        private String url = "redis://127.0.0.1:6379";
        private String password = "";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    public static class Sms {
        private String provider = "";
        private String webhookUrl = "";
        private String webhookSecret = "";

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }

        public String getWebhookUrl() {
            return webhookUrl;
        }

        public void setWebhookUrl(String webhookUrl) {
            this.webhookUrl = webhookUrl;
        }

        public String getWebhookSecret() {
            return webhookSecret;
        }

        public void setWebhookSecret(String webhookSecret) {
            this.webhookSecret = webhookSecret;
        }
    }

    public Redis getRedis() {
        return redis;
    }

    public void setRedis(Redis redis) {
        this.redis = redis;
    }

    public Sms getSms() {
        return sms;
    }

    public void setSms(Sms sms) {
        this.sms = sms;
    }

    public String getDataDir() {
        return dataDir;
    }

    public void setDataDir(String dataDir) {
        this.dataDir = dataDir;
    }

    public String getPersistenceMode() {
        return persistenceMode;
    }

    public void setPersistenceMode(String persistenceMode) {
        this.persistenceMode = persistenceMode;
    }

    public String getDatabaseUrl() {
        return databaseUrl;
    }

    public void setDatabaseUrl(String databaseUrl) {
        this.databaseUrl = databaseUrl;
    }

    public String getDatabaseUsername() {
        return databaseUsername;
    }

    public void setDatabaseUsername(String databaseUsername) {
        this.databaseUsername = databaseUsername;
    }

    public String getDatabasePassword() {
        return databasePassword;
    }

    public void setDatabasePassword(String databasePassword) {
        this.databasePassword = databasePassword;
    }

    public String getAdminToken() {
        return adminToken;
    }

    public void setAdminToken(String adminToken) {
        this.adminToken = adminToken;
    }

    public String getPaymentCallbackSecret() {
        return paymentCallbackSecret;
    }

    public void setPaymentCallbackSecret(String paymentCallbackSecret) {
        this.paymentCallbackSecret = paymentCallbackSecret;
    }

    public long getMaxRequestBytes() {
        return maxRequestBytes;
    }

    public void setMaxRequestBytes(long maxRequestBytes) {
        this.maxRequestBytes = maxRequestBytes;
    }

    public int getAuditLogLimit() {
        return auditLogLimit;
    }

    public void setAuditLogLimit(int auditLogLimit) {
        this.auditLogLimit = auditLogLimit;
    }

    public int getNotificationLimit() {
        return notificationLimit;
    }

    public void setNotificationLimit(int notificationLimit) {
        this.notificationLimit = notificationLimit;
    }

    public int getTrafficEventLimit() {
        return trafficEventLimit;
    }

    public void setTrafficEventLimit(int trafficEventLimit) {
        this.trafficEventLimit = trafficEventLimit;
    }

    public boolean isRateLimitEnabled() {
        return rateLimitEnabled;
    }

    public void setRateLimitEnabled(boolean rateLimitEnabled) {
        this.rateLimitEnabled = rateLimitEnabled;
    }

    public int getRateLimitWindowSeconds() {
        return rateLimitWindowSeconds;
    }

    public void setRateLimitWindowSeconds(int rateLimitWindowSeconds) {
        this.rateLimitWindowSeconds = rateLimitWindowSeconds;
    }

    public int getPublicWriteRateLimit() {
        return publicWriteRateLimit;
    }

    public void setPublicWriteRateLimit(int publicWriteRateLimit) {
        this.publicWriteRateLimit = publicWriteRateLimit;
    }

    public int getAdminWriteRateLimit() {
        return adminWriteRateLimit;
    }

    public void setAdminWriteRateLimit(int adminWriteRateLimit) {
        this.adminWriteRateLimit = adminWriteRateLimit;
    }

    public int getReadRateLimit() {
        return readRateLimit;
    }

    public void setReadRateLimit(int readRateLimit) {
        this.readRateLimit = readRateLimit;
    }

    public String getCorsAllowedOrigins() {
        return corsAllowedOrigins;
    }

    public void setCorsAllowedOrigins(String corsAllowedOrigins) {
        this.corsAllowedOrigins = corsAllowedOrigins;
    }

    public boolean isTrustProxyHeaders() {
        return trustProxyHeaders;
    }

    public void setTrustProxyHeaders(boolean trustProxyHeaders) {
        this.trustProxyHeaders = trustProxyHeaders;
    }

    public String getFieldEncryptionKey() {
        return fieldEncryptionKey;
    }

    public void setFieldEncryptionKey(String fieldEncryptionKey) {
        this.fieldEncryptionKey = fieldEncryptionKey;
    }
}
