package ru.promo.otp.service.notification;

public interface NotificationService {
    void sendCode(String destination, String code, String operationId);
}
