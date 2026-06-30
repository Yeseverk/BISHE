package com.bishe.platform.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public class StudentAccount {
    private String id;
    private String contact;
    private String displayName;
    private String token;
    private String tokenHash;
    private String status = "ACTIVE";
    private LocalDateTime lastLoginAt;
    private LocalDateTime createdAt;
    private long version;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String tokenHash) { this.tokenHash = tokenHash; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public LocalDateTime getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(LocalDateTime lastLoginAt) { this.lastLoginAt = lastLoginAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public long getVersion() { return version; }
    public void setVersion(long version) { this.version = version; }
}
