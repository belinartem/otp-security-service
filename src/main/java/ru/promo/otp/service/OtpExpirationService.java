package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import ru.promo.otp.dao.OtpCodeDao;

@Service
public class OtpExpirationService {
    private static final Logger logger = LoggerFactory.getLogger(OtpExpirationService.class);

    private final OtpCodeDao otpCodeDao;

    public OtpExpirationService(OtpCodeDao otpCodeDao) {
        this.otpCodeDao = otpCodeDao;
    }

    @Scheduled(fixedRateString = "${app.otp.expiration-check-rate-ms}")
    public void expireOldCodes() {
        int expiredCount = otpCodeDao.expireOldCodes();
        if (expiredCount > 0) {
            logger.info("Expired OTP codes: {}", expiredCount);
        }
    }
}
