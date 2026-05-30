package com.otp.model;

import com.otp.model.Enums.Role;

// модель пользователя: id, username, passwordHash, role
public class User {
    private final Long id;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(Long id, String username, String passwordHash, Role role) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    // Геттеры
    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }

    // Builder для удобства
    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long id;
        private String username;
        private String passwordHash;
        private Role role;

        public Builder id(Long id) { this.id = id; return this; }
        public Builder username(String username) { this.username = username; return this; }
        public Builder passwordHash(String hash) { this.passwordHash = hash; return this; }
        public Builder role(Role role) { this.role = role; return this; }

        public User build() {
            return new User(id, username, passwordHash, role);
        }
    }
}