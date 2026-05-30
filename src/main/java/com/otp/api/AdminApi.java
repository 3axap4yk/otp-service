package com.otp.api;

import com.otp.auth.AuthHandler;
import com.otp.db.OtpRepository;
import com.otp.db.UserRepository;
import com.otp.model.Enums.Role;
import com.otp.model.User;
import com.otp.util.Env;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

// Админ-эндпоинты: управление пользователями и конфигурацией OTP
public class AdminApi implements HttpHandler {
    private static final Logger log = LoggerFactory.getLogger(AdminApi.class);
    private static final Gson gson = new Gson();
    private final UserRepository userRepo = new UserRepository();
    private final OtpRepository otpRepo = new OtpRepository();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String token = extractToken(ex);
        if (token == null || !AuthHandler.isTokenValid(token) || AuthHandler.getRole(token) != Role.ADMIN) {
            sendJson(ex, 403, Map.of("error", "Forbidden"));
            return;
        }

        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();

        if ("GET".equals(method) && path.equals("/admin/users")) {
            handleGetUsers(ex);
        } else if ("DELETE".equals(method) && path.matches("/admin/users/\\d+")) {
            handleDeleteUser(ex, path);
        } else if ("GET".equals(method) && path.equals("/admin/config")) {
            handleGetConfig(ex);
        } else if ("PUT".equals(method) && path.equals("/admin/config")) {
            handleUpdateConfig(ex);
        } else {
            sendJson(ex, 404, Map.of("error", "Not found"));
        }
    }

    private void handleGetUsers(HttpExchange ex) throws IOException {
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : userRepo.findAllNonAdmin()) {
            list.add(Map.of("id", u.getId(), "username", u.getUsername(), "role", u.getRole().name()));
        }
        sendJson(ex, 200, list);
    }

    private void handleDeleteUser(HttpExchange ex, String path) throws IOException {
        try {
            long id = Long.parseLong(path.replace("/admin/users/", ""));
            otpRepo.deleteByUserId(id);
            if (userRepo.deleteById(id)) sendJson(ex, 200, Map.of("message", "Deleted"));
            else sendJson(ex, 404, Map.of("error", "Not found"));
        } catch (Exception e) {
            sendJson(ex, 400, Map.of("error", "Invalid ID"));
        }
    }

    private void handleGetConfig(HttpExchange ex) throws IOException {
        var cfg = otpRepo.getConfig();
        sendJson(ex, 200, Map.of("codeLength", cfg.codeLength(), "ttlSeconds", cfg.ttlSeconds()));
    }

    private void handleUpdateConfig(HttpExchange ex) throws IOException {
        Map body = gson.fromJson(new InputStreamReader(ex.getRequestBody()), Map.class);
        int len = ((Number) body.get("codeLength")).intValue();
        int ttl = ((Number) body.get("ttlSeconds")).intValue();
        if (len < 4 || len > 10 || ttl <= 0) {
            sendJson(ex, 400, Map.of("error", "Invalid values"));
            return;
        }
        if (otpRepo.updateConfig(len, ttl)) sendJson(ex, 200, Map.of("message", "Updated"));
        else sendJson(ex, 500, Map.of("error", "Failed"));
    }

    private String extractToken(HttpExchange ex) {
        String auth = ex.getRequestHeaders().getFirst("Authorization");
        return (auth != null && auth.startsWith("Bearer ")) ? auth.substring(7) : null;
    }

    private void sendJson(HttpExchange ex, int status, Object data) throws IOException {
        byte[] bytes = gson.toJson(data).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
        ex.close();
    }
}