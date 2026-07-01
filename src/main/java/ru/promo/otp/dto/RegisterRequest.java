package ru.promo.otp.dto;

import ru.promo.otp.model.Role;

public record RegisterRequest(
        String login,
        String password,
        Role role,
        String email,
        String phone,
        String telegramChatId
) {
}
