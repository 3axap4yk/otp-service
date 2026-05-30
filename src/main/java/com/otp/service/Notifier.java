package com.otp.service;

import com.otp.util.Env;
import jakarta.mail.Message;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.Properties;

// Отправка кодов через 4 канала (email, sms-эмулятор, telegram, файл) + запуск SMS-эмулятора
public class Notifier {
    private static final Logger log = LoggerFactory.getLogger(Notifier.class);

    // Запуск эмулятора SMS
    public static void startSmsEmulator() {
        int port = Env.getInt("SMS_PORT", 2775);
        new Thread(() -> {
            try (ServerSocket ss = new ServerSocket(port)) {
                log.info("📱 SMS Emulator on port {}", port);
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        Socket c = ss.accept();
                        handleSms(c);
                    } catch (SocketException e) {
                        if (!ss.isClosed()) log.warn("SMS client error", e);
                    }
                }
            } catch (IOException e) {
                log.error("SMS emulator error", e);
            }
        }, "sms-emulator").start();
    }

    private static void handleSms(Socket c) throws IOException {
        try (BufferedReader in = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(c.getOutputStream(), StandardCharsets.UTF_8), true)) {
            String cmd = in.readLine();
            if (cmd != null && cmd.startsWith("SEND:")) {
                String[] p = cmd.substring(5).split("\\|");
                log.info("📱 [EMU] To: {} | Code: {}", p.length > 0 ? p[0] : "?", p.length > 1 ? p[1] : "??????");
                out.println("OK");
            } else {
                out.println("ERR");
            }
        } finally {
            c.close();
        }
    }

    // Единый метод отправки
    public boolean send(String channel, String target, String code) {
        return switch (channel.toLowerCase()) {
            case "email" -> sendEmail(target, code);
            case "sms" -> sendSms(target, code);
            case "telegram" -> sendTelegram(target, code);
            case "file" -> saveToFile(target, code);
            default -> {
                log.warn("Unknown channel: {}", channel);
                yield false;
            }
        };
    }

    private boolean sendEmail(String to, String code) {
        try {
            Properties props = new Properties();
            props.put("mail.smtp.host", Env.get("EMAIL_HOST"));
            props.put("mail.smtp.port", Env.get("EMAIL_PORT", "587"));
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");

            Session session = Session.getInstance(props, new jakarta.mail.Authenticator() {
                protected jakarta.mail.PasswordAuthentication getPasswordAuthentication() {
                    return new jakarta.mail.PasswordAuthentication(
                            Env.get("EMAIL_USER"),
                            Env.get("EMAIL_PASSWORD")
                    );
                }
            });

            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(Env.get("EMAIL_FROM")));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));
            message.setSubject("Your OTP Code");
            message.setText("Your verification code: " + code);

            Transport.send(message);
            log.info("✉️ Email sent to {}", to);
            return true;
        } catch (Exception e) {
            log.error("Email error", e);
            return false;
        }
    }

    private boolean sendSms(String phone, String code) {
        try (Socket socket = new Socket(Env.get("SMS_HOST", "localhost"), Env.getInt("SMS_PORT", 2775));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
            out.println("SEND:" + phone + "|" + code);
            String response = in.readLine();
            boolean ok = response != null && response.startsWith("OK");
            if (ok) log.info("📱 SMS sent to {} (emulated)", phone);
            return ok;
        } catch (IOException e) {
            log.error("SMS error", e);
            return false;
        }
    }

    private boolean sendTelegram(String chatId, String code) {
        try {
            // проверка: доступен ли api.telegram.org
            InetAddress.getByName("api.telegram.org");

            String token = Env.get("TG_BOT_TOKEN");
            if (token == null || token.isBlank()) {
                log.warn("Telegram token not configured");
                return false;
            }

            String msg = URLEncoder.encode("🔐 Your code: " + code, StandardCharsets.UTF_8);
            String url = String.format("https://api.telegram.org/bot%s/sendMessage?chat_id=%s&text=%s",
                    token, chatId, msg);

            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(java.time.Duration.ofSeconds(5))
                    .build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                log.info("🤖 Telegram sent to chat_id={}", chatId);
                return true;
            } else {
                log.warn("Telegram API error: {} | Body: {}", response.statusCode(), response.body());
                return false;
            }
        } catch (UnknownHostException e) {
            log.warn("Telegram API unreachable (no DNS/internet)");
            return false;
        } catch (Exception e) {
            log.error("Telegram error", e);
            return false;
        }
    }

    private boolean saveToFile(String username, String code) {
        try {
            String line = String.format("[%s] User: %s | Code: %s%n",
                    LocalDateTime.now(), username, code);
            Files.writeString(Path.of("otp_codes.log"), line,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            log.info("💾 Code saved to file for user={}", username);
            return true;
        } catch (IOException e) {
            log.error("File error", e);
            return false;
        }
    }
}