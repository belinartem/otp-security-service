package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.promo.otp.dao.OtpConfigDao;
import ru.promo.otp.dto.UpdateOtpConfigRequest;
import ru.promo.otp.exception.ApiException;
import ru.promo.otp.model.OtpConfig;

@Service
public class OtpConfigService {
    private static final Logger logger = LoggerFactory.getLogger(OtpConfigService.class);

    private final OtpConfigDao otpConfigDao;

    public OtpConfigService(OtpConfigDao otpConfigDao) {
        this.otpConfigDao = otpConfigDao;
    }

    public OtpConfig getConfig() {
        return otpConfigDao.getConfig();
    }

    public OtpConfig updateConfig(UpdateOtpConfigRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (request.codeLength() == null || request.codeLength() < 4 || request.codeLength() > 10) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Code length must be between 4 and 10");
        }
        if (request.ttlSeconds() == null || request.ttlSeconds() < 30 || request.ttlSeconds() > 86400) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "TTL must be between 30 and 86400 seconds");
        }

        OtpConfig config = otpConfigDao.updateConfig(request.codeLength(), request.ttlSeconds());
        logger.info("OTP config updated: codeLength={}, ttlSeconds={}", config.getCodeLength(), config.getTtlSeconds());
        return config;
    }
}
