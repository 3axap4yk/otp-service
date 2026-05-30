package com.otp.util;

import com.otp.db.OtpRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.time.LocalDateTime;
import java.util.concurrent.*;

// Фоновая задача: каждую минуту помечает просроченные OTP-коды как EXPIRED
public class Scheduler {
    private static final Logger log = LoggerFactory.getLogger(Scheduler.class);
    private static final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    public static void start() {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                int n = new OtpRepository().markExpired(LocalDateTime.now());
                if (n > 0) log.info("Expired {} OTPs", n);
            } catch (Exception e) { log.error("Scheduler error", e); }
        }, 60, 60, TimeUnit.SECONDS);
        log.info("Scheduler started");
    }

    public static void stop() {
        scheduler.shutdown();
        try { if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) scheduler.shutdownNow(); }
        catch (InterruptedException e) { scheduler.shutdownNow(); Thread.currentThread().interrupt(); }
    }
}