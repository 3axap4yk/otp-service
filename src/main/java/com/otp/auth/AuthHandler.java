package com.otp.auth;

import com.otp.db.UserRepository;
import com.otp.model.Enums.Role;
import com.otp.model.User;
import com.otp.util.Env;
import io.jsonwebtoken.*;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Date;

// Регистрация, логин и генерация JWT-токенов с проверкой роли
public class AuthHandler {
    private static final Logger log = LoggerFactory.getLogger(AuthHandler.class);
    private static final String JWT_SECRET = Env.get("JWT_SECRET");
    private static final long JWT_TTL = Env.getInt("JWT_EXPIRATION_MS", 1800000);

    private final UserRepository userRepo = new UserRepository();

    // === Регистрация ===
    public record RegisterResult(boolean success, String message, Long userId) {}

    public RegisterResult register(String username, String password, String roleStr) {
        if (username == null || username.isBlank() || password == null || password.length() < 6) {
            return new RegisterResult(false, "Invalid username or password", null);
        }
        if (userRepo.findByUsername(username).isPresent()) {
            return new RegisterResult(false, "User already exists", null);
        }
        Role role;
        try { role = Role.valueOf(roleStr.toUpperCase()); }
        catch (IllegalArgumentException e) { return new RegisterResult(false, "Invalid role", null); }

        if (role == Role.ADMIN && userRepo.countAdmins() >= 1) {
            return new RegisterResult(false, "Admin already exists", null);
        }
        String hash = Password.hash(password);
        User user = userRepo.save(username, hash, role);
        log.info("Registered: {} ({})", username, role);
        return new RegisterResult(true, "Success", user.getId());
    }

    // === Логин ===
    public record LoginResult(boolean success, String message, String token) {}

    public LoginResult login(String username, String password) {
        User user = userRepo.findByUsername(username).orElse(null);
        if (user == null || !Password.verify(password, user.getPasswordHash())) {
            log.warn("Login failed: {}", username);
            return new LoginResult(false, "Invalid credentials", null);
        }
        String token = generateToken(username, user.getRole());
        log.info("Logged in: {}", username);
        return new LoginResult(true, "Success", token);
    }

    // === JWT утилиты ===
    public static String generateToken(String username, Role role) {
        return Jwts.builder()
                .setSubject(username)
                .claim("role", role.name())
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + JWT_TTL))
                .signWith(SignatureAlgorithm.HS256, JWT_SECRET)
                .compact();
    }

    public static Claims validateToken(String token) {
        return Jwts.parser().setSigningKey(JWT_SECRET).parseClaimsJws(token).getBody();
    }

    public static String getUsername(String token) {
        return validateToken(token).getSubject();
    }

    public static Role getRole(String token) {
        return Role.valueOf(validateToken(token).get("role", String.class));
    }

    public static boolean isTokenValid(String token) {
        try {
            Claims c = validateToken(token);
            return c.getExpiration().after(new Date());
        } catch (Exception e) { return false; }
    }
}