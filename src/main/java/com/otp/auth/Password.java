package com.otp.auth;

import org.mindrot.jbcrypt.BCrypt;

// Хэширование и проверка паролей через BCrypt.
public class Password {
    public static String hash(String plain) {
        return BCrypt.hashpw(plain, BCrypt.gensalt(12));
    }
    public static boolean verify(String plain, String hashed) {
        return BCrypt.checkpw(plain, hashed);
    }
}