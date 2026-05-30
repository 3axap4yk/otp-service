package com.otp.db;

import com.otp.model.Enums.OtpStatus;
import com.otp.model.OtpCode;
import com.otp.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

// JDBC-доступ к otp_codes и otp_config: сохранение кодов, обновление статуса
public class OtpRepository {
    private static final Logger log = LoggerFactory.getLogger(OtpRepository.class);

    public OtpCode save(Long userId, String operationId, String codeHash, LocalDateTime expiresAt) {
        String sql = """
            INSERT INTO otp_codes (user_id, operation_id, code_hash, status, expires_at)
            VALUES (?, ?, ?, 'ACTIVE', ?)
            RETURNING id, created_at
            """;
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            stmt.setString(2, operationId);
            stmt.setString(3, codeHash);
            stmt.setTimestamp(4, Timestamp.valueOf(expiresAt));
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return new OtpCode(
                            rs.getLong("id"), userId, operationId, codeHash,
                            OtpStatus.ACTIVE, rs.getTimestamp("created_at").toLocalDateTime(), expiresAt
                    );
                }
            }
        } catch (SQLException e) {
            log.error("Error saving OTP code", e);
            throw new RuntimeException("Failed to save OTP", e);
        }
        throw new RuntimeException("Failed to save OTP");
    }

    public Optional<OtpCode> findByOperationId(String operationId) {
        String sql = "SELECT * FROM otp_codes WHERE operation_id = ? ORDER BY created_at DESC LIMIT 1";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, operationId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) return mapToOtpCode(rs);
            }
        } catch (SQLException e) {
            log.error("Error finding OTP by operationId: {}", operationId, e);
        }
        return Optional.empty();
    }

    public boolean updateStatus(Long otpId, OtpStatus newStatus) {
        String sql = "UPDATE otp_codes SET status = ? WHERE id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newStatus.name());
            stmt.setLong(2, otpId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Error updating OTP status", e);
            return false;
        }
    }

    public int markExpired(LocalDateTime now) {
        String sql = "UPDATE otp_codes SET status = 'EXPIRED' WHERE status = 'ACTIVE' AND expires_at < ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, Timestamp.valueOf(now));
            int updated = stmt.executeUpdate();
            if (updated > 0) log.info("Marked {} OTP codes as EXPIRED", updated);
            return updated;
        } catch (SQLException e) {
            log.error("Error marking expired OTP codes", e);
            return 0;
        }
    }

    public void deleteByUserId(Long userId) {
        String sql = "DELETE FROM otp_codes WHERE user_id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, userId);
            stmt.executeUpdate();
            log.info("Deleted OTP codes for user: {}", userId);
        } catch (SQLException e) {
            log.error("Error deleting OTP codes for user: {}", userId, e);
        }
    }

    // Конфигурация
    public record OtpConfig(int codeLength, int ttlSeconds) {}

    public OtpConfig getConfig() {
        String sql = "SELECT code_length, ttl_seconds FROM otp_config WHERE id = 1";
        try (Connection conn = Db.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return new OtpConfig(rs.getInt("code_length"), rs.getInt("ttl_seconds"));
            }
        } catch (SQLException e) {
            log.error("Error reading OTP config", e);
        }
        return new OtpConfig(6, 300); // дефолт
    }

    public boolean updateConfig(int codeLength, int ttlSeconds) {
        String sql = "UPDATE otp_config SET code_length = ?, ttl_seconds = ? WHERE id = 1";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, codeLength);
            stmt.setInt(2, ttlSeconds);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Error updating OTP config", e);
            return false;
        }
    }

    private Optional<OtpCode> mapToOtpCode(ResultSet rs) throws SQLException {
        return Optional.of(new OtpCode(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("operation_id"),
                rs.getString("code_hash"),
                OtpStatus.valueOf(rs.getString("status")),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("expires_at").toLocalDateTime()
        ));
    }
}