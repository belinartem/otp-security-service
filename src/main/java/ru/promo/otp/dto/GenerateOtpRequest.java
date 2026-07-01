package ru.promo.otp.dto;

import ru.promo.otp.model.NotificationChannel;

public record GenerateOtpRequest(
        String operationId,
        NotificationChannel channel,
        String destination
) {
}
