package ru.promo.otp.service.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

@Service
public class TelegramNotificationService implements NotificationService {
    private static final Logger logger = LoggerFactory.getLogger(TelegramNotificationService.class);

    private final String botToken;
    private final String apiUrl;
    private final HttpClient httpClient;

    public TelegramNotificationService(
            @Value("${app.telegram.bot-token}") String botToken,
            @Value("${app.telegram.api-url}") String apiUrl
    ) {
        this.botToken = botToken;
        this.apiUrl = apiUrl;
        this.httpClient = HttpClient.newHttpClient();
    }

    @Override
    public void sendCode(String destination, String code, String operationId) {
        if (!StringUtils.hasText(destination)) {
            throw new IllegalArgumentException("Telegram chatId destination is required");
        }
        if (!StringUtils.hasText(botToken) || "YOUR_BOT_TOKEN".equals(botToken)) {
            throw new IllegalStateException("Telegram bot token is not configured");
        }

        String text = "Your verification code for operation " + operationId + " is: " + code;
        String url = "%s/bot%s/sendMessage?chat_id=%s&text=%s".formatted(
                apiUrl,
                botToken,
                urlEncode(destination),
                urlEncode(text)
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("Telegram API error. Status code: " + response.statusCode()
                        + ", body: " + response.body());
            }
            logger.info("OTP code sent by Telegram to chatId={}", destination);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Telegram request interrupted", e);
        } catch (IOException e) {
            throw new RuntimeException("Failed to send Telegram message", e);
        }
    }

    private String urlEncode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
