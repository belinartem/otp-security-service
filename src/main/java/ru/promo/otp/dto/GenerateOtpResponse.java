package ru.promo.otp.dto;

import ru.promo.otp.model.NotificationChannel;

import java.time.LocalDateTime;

public record GenerateOtpResponse(
        String operationId,
        NotificationChannel channel,
        LocalDateTime expiresAt,
        String message
) {
}
