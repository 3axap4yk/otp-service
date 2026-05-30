package com.otp.service;

import com.otp.db.OtpRepository;
import com.otp.db.UserRepository;
import com.otp.model.Enums.OtpStatus;
import com.otp.model.OtpCode;
import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.security.SecureRandom;
import java.time.LocalDateTime;

// Бизнес-логика OTP: генерация кода, хэширование, проверка валидности
public class OtpService {
    private static final Logger log = LoggerFactory.getLogger(OtpService.class);
    private final UserRepository userRepo = new UserRepository();
    private final OtpRepository otpRepo = new OtpRepository();
    private final SecureRandom random = new SecureRandom();

    public String generateCode(int length) {
        int max = (int) Math.pow(10, length);
        return String.format("%0" + length + "d", random.nextInt(max));
    }

    public String generateAndSave(String username, String operationId) {
        var user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found: " + username));
        var cfg = otpRepo.getConfig();
        String code = generateCode(cfg.codeLength());
        String hash = BCrypt.hashpw(code, BCrypt.gensalt());
        LocalDateTime expires = LocalDateTime.now().plusSeconds(cfg.ttlSeconds());
        otpRepo.save(user.getId(), operationId, hash, expires);
        log.info("OTP generated: user={}, op={}", username, operationId);
        return code;
    }

    public boolean validate(String username, String operationId, String inputCode) {
        var user = userRepo.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
        var otpOpt = otpRepo.findByOperationId(operationId);
        if (otpOpt.isEmpty()) return false;
        OtpCode otp = otpOpt.get();
        if (otp.getUserId() != user.getId() || !otp.isActive()) return false;
        if (BCrypt.checkpw(inputCode, otp.getCodeHash())) {
            otpRepo.updateStatus(otp.getId(), OtpStatus.USED);
            log.info("OTP validated: user={}, op={}", username, operationId);
            return true;
        }
        return false;
    }
}