package com.otp;

import com.otp.api.AdminApi;
import com.otp.api.UserApi;
import com.otp.auth.AuthHandler;
import com.otp.db.Db;
import com.otp.service.Notifier;
import com.otp.util.Env;
import com.otp.util.Scheduler;
import com.sun.net.httpserver.HttpServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.net.InetSocketAddress;

// Точка входа: инициализирует БД, SMS-эмулятор, планировщик и HTTP-сервер
public class App {
    private static final Logger log = LoggerFactory.getLogger(App.class);

    public static void main(String[] args) throws Exception {
        log.info("🚀 OTP Backend starting...");

        Db.init();
        log.info("✅ DB connected");

        Notifier.startSmsEmulator();
        log.info("✅ SMS Emulator started");

        Scheduler.start();
        log.info("✅ Scheduler started");

        int port = Env.getInt("SERVER_PORT", 8080);
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Роутинг
        server.createContext("/register", ex -> handleAuth(ex, true));
        server.createContext("/login", ex -> handleAuth(ex, false));
        server.createContext("/admin", new AdminApi());
        server.createContext("/otp", new UserApi());
        server.createContext("/", ex -> {
            String r = "{\"status\":\"ok\"}";
            ex.sendResponseHeaders(200, r.length());
            ex.getResponseBody().write(r.getBytes());
            ex.close();
        });

        server.setExecutor(null);
        server.start();
        log.info("✅ Server on http://localhost:{}", port);

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            Scheduler.stop(); Db.close(); server.stop(0);
            log.info("👋 Shutdown complete");
        }));

        log.info("🎉 Ready!");
    }

    // Простой хэндлер для /register и /login
    private static void handleAuth(com.sun.net.httpserver.HttpExchange ex, boolean isRegister) {
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                ex.sendResponseHeaders(405, -1); ex.close(); return;
            }
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(ex.getRequestBody(), java.nio.charset.StandardCharsets.UTF_8));
            com.google.gson.JsonObject json = com.google.gson.JsonParser.parseReader(r).getAsJsonObject();
            String user = json.get("username").getAsString();
            String pass = json.get("password").getAsString();

            AuthHandler auth = new AuthHandler();
            Object result = isRegister
                    ? auth.register(user, pass, json.has("role") ? json.get("role").getAsString() : "USER")
                    : auth.login(user, pass);

            String resp = new com.google.gson.Gson().toJson(result);
            ex.getResponseHeaders().set("Content-Type", "application/json");
            ex.sendResponseHeaders(200, resp.length());
            ex.getResponseBody().write(resp.getBytes());
            ex.close();
        } catch (Exception e) {
            log.error("Auth error", e);
            try { ex.sendResponseHeaders(500, -1); ex.close(); } catch (Exception ignored) {}
        }
    }
}