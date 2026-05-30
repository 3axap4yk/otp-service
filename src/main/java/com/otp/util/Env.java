package com.otp.util;

import io.github.cdimascio.dotenv.Dotenv;

// Чтение переменных окружения из файла .env
public class Env {
    private static final Dotenv env = Dotenv.load();

    public static String get(String key) {
        return env.get(key);
    }

    public static String get(String key, String defaultValue) {
        return env.get(key, defaultValue);
    }

    public static int getInt(String key, int defaultValue) {
        try {
            return Integer.parseInt(env.get(key));
        } catch (Exception e) {
            return defaultValue;
        }
    }
}