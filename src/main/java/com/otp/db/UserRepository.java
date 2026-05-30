package com.otp.db;

import com.otp.model.Enums.Role;
import com.otp.model.User;
import com.otp.util.Env;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.sql.*;
import java.util.*;

// JDBC-доступ к таблице users: поиск, сохранение, удаление, список не-админов
public class UserRepository {
    private static final Logger log = LoggerFactory.getLogger(UserRepository.class);

    public Optional<User> findByUsername(String username) {
        String sql = "SELECT id, username, password_hash, role FROM users WHERE username = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new User(
                            rs.getLong("id"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            Role.valueOf(rs.getString("role"))
                    ));
                }
            }
        } catch (SQLException e) {
            log.error("Error finding user by username: {}", username, e);
        }
        return Optional.empty();
    }

    public Optional<User> findById(Long id) {
        String sql = "SELECT id, username, password_hash, role FROM users WHERE id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(new User(
                            rs.getLong("id"),
                            rs.getString("username"),
                            rs.getString("password_hash"),
                            Role.valueOf(rs.getString("role"))
                    ));
                }
            }
        } catch (SQLException e) {
            log.error("Error finding user by id: {}", id, e);
        }
        return Optional.empty();
    }

    public User save(String username, String passwordHash, Role role) {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?) RETURNING id";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, passwordHash);
            stmt.setString(3, role.name());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    log.info("User saved: {}", username);
                    return new User(rs.getLong("id"), username, passwordHash, role);
                }
            }
        } catch (SQLException e) {
            log.error("Error saving user: {}", username, e);
            throw new RuntimeException("Failed to save user", e);
        }
        throw new RuntimeException("Failed to save user");
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = Db.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setLong(1, id);
            int affected = stmt.executeUpdate();
            if (affected > 0) {
                log.info("User deleted: id={}", id);
                return true;
            }
        } catch (SQLException e) {
            log.error("Error deleting user: {}", id, e);
        }
        return false;
    }

    public List<User> findAllNonAdmin() {
        List<User> users = new ArrayList<>();
        String sql = "SELECT id, username, password_hash, role FROM users WHERE role != 'ADMIN'";
        try (Connection conn = Db.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                users.add(new User(
                        rs.getLong("id"),
                        rs.getString("username"),
                        rs.getString("password_hash"),
                        Role.valueOf(rs.getString("role"))
                ));
            }
        } catch (SQLException e) {
            log.error("Error fetching non-admin users", e);
        }
        return users;
    }

    public long countAdmins() {
        String sql = "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'";
        try (Connection conn = Db.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getLong(1);
        } catch (SQLException e) {
            log.error("Error counting admins", e);
        }
        return 0;
    }
}