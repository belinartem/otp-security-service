package ru.promo.otp.security;

import ru.promo.otp.model.Role;

public record AuthenticatedUser(Long id, String login, Role role) {
}
