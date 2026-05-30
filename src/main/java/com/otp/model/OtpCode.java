package com.otp.model;

import com.otp.model.Enums.OtpStatus;
import java.time.LocalDateTime;

// модель OTP-кода: хэш, статус, срок жизни, привязка к пользователю
public class OtpCode {
    private final Long id;
    private final Long userId;
    private final String operationId;
    private final String codeHash;
    private final OtpStatus status;
    private final LocalDateTime createdAt;
    private final LocalDateTime expiresAt;

    public OtpCode(Long id, Long userId, String operationId, String codeHash,
                   OtpStatus status, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.id = id;
        this.userId = userId;
        this.operationId = operationId;
        this.codeHash = codeHash;
        this.status = status;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    // Геттеры
    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getOperationId() { return operationId; }
    public String getCodeHash() { return codeHash; }
    public OtpStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isActive() {
        return status == OtpStatus.ACTIVE && !isExpired();
    }
}