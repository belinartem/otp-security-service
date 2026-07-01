package ru.promo.otp.service.notification;

import org.springframework.stereotype.Component;
import ru.promo.otp.model.NotificationChannel;

@Component
public class NotificationDispatcher {
    private final EmailNotificationService emailNotificationService;
    private final SmsNotificationService smsNotificationService;
    private final TelegramNotificationService telegramNotificationService;
    private final FileNotificationService fileNotificationService;

    public NotificationDispatcher(EmailNotificationService emailNotificationService,
                                  SmsNotificationService smsNotificationService,
                                  TelegramNotificationService telegramNotificationService,
                                  FileNotificationService fileNotificationService) {
        this.emailNotificationService = emailNotificationService;
        this.smsNotificationService = smsNotificationService;
        this.telegramNotificationService = telegramNotificationService;
        this.fileNotificationService = fileNotificationService;
    }

    public void send(NotificationChannel channel, String destination, String code, String operationId) {
        switch (channel) {
            case EMAIL -> emailNotificationService.sendCode(destination, code, operationId);
            case SMS -> smsNotificationService.sendCode(destination, code, operationId);
            case TELEGRAM -> telegramNotificationService.sendCode(destination, code, operationId);
            case FILE -> fileNotificationService.sendCode(destination, code, operationId);
        }
    }
}
