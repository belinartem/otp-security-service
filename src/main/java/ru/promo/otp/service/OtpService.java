package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.promo.otp.dao.OtpCodeDao;
import ru.promo.otp.dao.OtpConfigDao;
import ru.promo.otp.dto.GenerateOtpRequest;
import ru.promo.otp.dto.GenerateOtpResponse;
import ru.promo.otp.dto.ValidateOtpRequest;
import ru.promo.otp.dto.ValidateOtpResponse;
import ru.promo.otp.exception.ApiException;
import ru.promo.otp.model.NotificationChannel;
import ru.promo.otp.model.OtpCode;
import ru.promo.otp.model.OtpConfig;
import ru.promo.otp.model.OtpStatus;
import ru.promo.otp.model.User;
import ru.promo.otp.security.AuthenticatedUser;
import ru.promo.otp.service.notification.NotificationDispatcher;

import java.time.LocalDateTime;

@Service
public class OtpService {
    private static final Logger logger = LoggerFactory.getLogger(OtpService.class);

    private final OtpCodeDao otpCodeDao;
    private final OtpConfigDao otpConfigDao;
    private final UserService userService;
    private final OtpGenerator otpGenerator;
    private final NotificationDispatcher notificationDispatcher;

    public OtpService(OtpCodeDao otpCodeDao,
                      OtpConfigDao otpConfigDao,
                      UserService userService,
                      OtpGenerator otpGenerator,
                      NotificationDispatcher notificationDispatcher) {
        this.otpCodeDao = otpCodeDao;
        this.otpConfigDao = otpConfigDao;
        this.userService = userService;
        this.otpGenerator = otpGenerator;
        this.notificationDispatcher = notificationDispatcher;
    }

    public GenerateOtpResponse generate(AuthenticatedUser currentUser, GenerateOtpRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (!StringUtils.hasText(request.operationId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "operationId is required");
        }
        if (request.channel() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "channel is required");
        }

        User user = userService.getById(currentUser.id());
        OtpConfig config = otpConfigDao.getConfig();
        String code = otpGenerator.generate(config.getCodeLength());
        LocalDateTime expiresAt = LocalDateTime.now().plusSeconds(config.getTtlSeconds());

        OtpCode otpCode = new OtpCode();
        otpCode.setUserId(user.getId());
        otpCode.setOperationId(request.operationId().trim());
        otpCode.setCode(code);
        otpCode.setStatus(OtpStatus.ACTIVE);
        otpCode.setExpiresAt(expiresAt);

        OtpCode savedCode = otpCodeDao.create(otpCode);
        String destination = resolveDestination(user, request.channel(), request.destination());

        try {
            notificationDispatcher.send(request.channel(), destination, code, savedCode.getOperationId());
        } catch (Exception e) {
            logger.error("Failed to send OTP code: userId={}, operationId={}, channel={}",
                    user.getId(), savedCode.getOperationId(), request.channel(), e);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "OTP code was generated, but sending failed: " + e.getMessage());
        }

        logger.info("OTP generated: userId={}, operationId={}, channel={}, expiresAt={}",
                user.getId(), savedCode.getOperationId(), request.channel(), savedCode.getExpiresAt());

        return new GenerateOtpResponse(
                savedCode.getOperationId(),
                request.channel(),
                savedCode.getExpiresAt(),
                "OTP code generated and sent via " + request.channel()
        );
    }

    public ValidateOtpResponse validate(AuthenticatedUser currentUser, ValidateOtpRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (!StringUtils.hasText(request.operationId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "operationId is required");
        }
        if (!StringUtils.hasText(request.code())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "code is required");
        }

        otpCodeDao.expireOldCodes();

        OtpCode otpCode = otpCodeDao.findLatestByUserOperationAndCode(
                        currentUser.id(),
                        request.operationId().trim(),
                        request.code().trim()
                )
                .orElse(null);

        if (otpCode == null) {
            logger.warn("OTP validation failed: code not found, userId={}, operationId={}",
                    currentUser.id(), request.operationId());
            return new ValidateOtpResponse(false, "Invalid OTP code");
        }

        if (otpCode.getStatus() == OtpStatus.USED) {
            return new ValidateOtpResponse(false, "OTP code has already been used");
        }

        if (otpCode.getStatus() == OtpStatus.EXPIRED || otpCode.getExpiresAt().isBefore(LocalDateTime.now())) {
            otpCodeDao.markExpired(otpCode.getId());
            return new ValidateOtpResponse(false, "OTP code has expired");
        }

        otpCodeDao.markUsed(otpCode.getId());
        logger.info("OTP validation success: userId={}, operationId={}", currentUser.id(), request.operationId());
        return new ValidateOtpResponse(true, "OTP code is valid");
    }

    private String resolveDestination(User user, NotificationChannel channel, String requestDestination) {
        if (StringUtils.hasText(requestDestination)) {
            return requestDestination.trim();
        }
        return switch (channel) {
            case EMAIL -> user.getEmail();
            case SMS -> user.getPhone();
            case TELEGRAM -> user.getTelegramChatId();
            case FILE -> user.getLogin();
        };
    }
}
