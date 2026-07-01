package ru.promo.otp.service.notification;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Properties;

@Service
public class EmailNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(EmailNotificationService.class);

    private final String username;
    private final String password;
    private final String fromEmail;
    private final Session session;

    public EmailNotificationService(
            @Value("${app.email.username}") String username,
            @Value("${app.email.password}") String password,
            @Value("${app.email.from}") String fromEmail,
            @Value("${app.email.smtp.host}") String host,
            @Value("${app.email.smtp.port}") String port,
            @Value("${app.email.smtp.auth}") String auth,
            @Value("${app.email.smtp.starttls.enable}") String startTls
    ) {
        this.username = username;
        this.password = password;
        this.fromEmail = fromEmail;

        Properties properties = new Properties();
        properties.put("mail.smtp.host", host);
        properties.put("mail.smtp.port", port);
        properties.put("mail.smtp.auth", auth);
        properties.put("mail.smtp.starttls.enable", startTls);

        this.session = Session.getInstance(properties, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
    }

    @Override
    public void sendCode(String destination, String code, String operationId) {
        if (!StringUtils.hasText(destination)) {
            throw new IllegalArgumentException("Email destination is required");
        }
        try {
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(fromEmail));
            message.setRecipient(Message.RecipientType.TO, new InternetAddress(destination));
            message.setSubject("Your OTP Code");
            message.setText("Your verification code for operation " + operationId + " is: " + code);
            Transport.send(message);
            logger.info("OTP code sent by email to {}", destination);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send email", e);
        }
    }
}
