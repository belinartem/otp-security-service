package ru.promo.otp.dto;

public record UpdateOtpConfigRequest(Integer codeLength, Integer ttlSeconds) {
}
