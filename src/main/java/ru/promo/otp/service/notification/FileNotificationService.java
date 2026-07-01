package ru.promo.otp.service.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

@Service
public class FileNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(FileNotificationService.class);

    private final Path otpPath;

    public FileNotificationService(@Value("${app.file.otp-path}") String otpPath) {
        this.otpPath = Path.of(otpPath);
    }

    @Override
    public void sendCode(String destination, String code, String operationId) {
        String line = "Time: %s | Destination: %s | Operation: %s | Code: %s%n"
                .formatted(LocalDateTime.now(), destination == null ? "FILE" : destination, operationId, code);
        try {
            Files.writeString(
                    otpPath,
                    line,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND
            );
            logger.info("OTP code saved to file: {}", otpPath.toAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException("Failed to save OTP code to file", e);
        }
    }
}
