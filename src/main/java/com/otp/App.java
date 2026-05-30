package com.otp;

import com.otp.util.Env;
import com.otp.db.Db;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class App {
    private static final Logger log = LoggerFactory.getLogger(App.class);

    public static void main(String[] args) {
        log.info("🚀 OTP Backend starting...");

        try {
            // Инициализация БД (на VM подключится реально)
            Db.init();
            log.info("✅ Database initialized");

            // TODO: Запуск HTTP-сервера (реализуем на следующем шаге)
            // TODO: Запуск SMS-эмулятора (реализуем на следующем шаге)
            // TODO: Запуск планировщика (реализуем на следующем шаге)

            log.info("🎉 App initialized (development mode)");

        } catch (Exception e) {
            log.error("❌ Failed to start application", e);
            System.exit(1);
        }
    }
}