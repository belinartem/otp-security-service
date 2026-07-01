package ru.promo.otp.dto;

public record ValidateOtpRequest(String operationId, String code) {
}
