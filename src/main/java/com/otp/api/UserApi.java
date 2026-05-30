package com.otp.api;

import com.otp.auth.AuthHandler;
import com.otp.service.OtpService;
import com.otp.service.Notifier;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Map;

// Пользовательские эндпоинты: генерация и валидация OTP-кодов
public class UserApi implements HttpHandler {
    private static final Logger log = LoggerFactory.getLogger(UserApi.class);
    private static final Gson gson = new Gson();
    private final OtpService otpService = new OtpService();
    private final Notifier notifier = new Notifier();

    @Override
    public void handle(HttpExchange ex) throws IOException {
        String token = extractToken(ex);
        if (token == null || !AuthHandler.isTokenValid(token)) {
            sendJson(ex, 401, Map.of("error", "Unauthorized"));
            return;
        }
        String username = AuthHandler.getUsername(token);

        String method = ex.getRequestMethod();
        String path = ex.getRequestURI().getPath();

        if ("POST".equals(method) && path.equals("/otp/generate")) {
            handleGenerate(ex, username);
        } else if ("POST".equals(method) && path.equals("/otp/validate")) {
            handleValidate(ex, username);
        } else {
            sendJson(ex, 404, Map.of("error", "Not found"));
        }
    }

    private void handleGenerate(HttpExchange ex, String username) throws IOException {
        Map body = gson.fromJson(new InputStreamReader(ex.getRequestBody()), Map.class);
        String opId = (String) body.get("operationId");
        String channel = (String) body.getOrDefault("channel", "file");
        String target = (String) body.get("target");

        try {
            String code = otpService.generateAndSave(username, opId);
            boolean sent = notifier.send(channel, target != null ? target : username, code);
            if (sent) sendJson(ex, 200, Map.of("message", "Sent", "operationId", opId));
            else sendJson(ex, 500, Map.of("error", "Send failed"));
        } catch (Exception e) {
            log.error("Generate error", e);
            sendJson(ex, 500, Map.of("error", "Internal error"));
        }
    }

    private void handleValidate(HttpExchange ex, String username) throws IOException {
        Map body = gson.fromJson(new InputStreamReader(ex.getRequestBody()), Map.class);
        String opId = (String) body.get("operationId");
        String code = (String) body.get("code");

        if (otpService.validate(username, opId, code)) {
            sendJson(ex, 200, Map.of("message", "Valid", "valid", true));
        } else {
            sendJson(ex, 400, Map.of("message", "Invalid", "valid", false));
        }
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