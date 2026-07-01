package ru.promo.otp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.promo.otp.dao.UserDao;
import ru.promo.otp.dto.LoginRequest;
import ru.promo.otp.dto.LoginResponse;
import ru.promo.otp.dto.RegisterRequest;
import ru.promo.otp.dto.UserResponse;
import ru.promo.otp.exception.ApiException;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;
import ru.promo.otp.security.AuthenticatedUser;
import ru.promo.otp.security.JwtService;
import ru.promo.otp.security.PasswordService;

@Service
public class AuthService {
    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserDao userDao;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public AuthService(UserDao userDao, PasswordService passwordService, JwtService jwtService) {
        this.userDao = userDao;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
    }

    public UserResponse register(RegisterRequest request) {
        validateRegisterRequest(request);

        Role role = request.role() == null ? Role.USER : request.role();
        if (role == Role.ADMIN && userDao.existsAdmin()) {
            throw new ApiException(HttpStatus.CONFLICT, "Administrator already exists");
        }

        User user = new User();
        user.setLogin(request.login().trim());
        user.setPasswordHash(passwordService.hash(request.password()));
        user.setRole(role);
        user.setEmail(trimToNull(request.email()));
        user.setPhone(trimToNull(request.phone()));
        user.setTelegramChatId(trimToNull(request.telegramChatId()));

        try {
            User saved = userDao.create(user);
            logger.info("Registered new user: id={}, login={}, role={}", saved.getId(), saved.getLogin(), saved.getRole());
            return toResponse(saved);
        } catch (DuplicateKeyException e) {
            throw new ApiException(HttpStatus.CONFLICT, "User with this login already exists");
        }
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null || !StringUtils.hasText(request.login()) || !StringUtils.hasText(request.password())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Login and password are required");
        }

        User user = userDao.findByLogin(request.login().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid login or password"));

        if (!passwordService.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid login or password");
        }

        String token = jwtService.generateToken(new AuthenticatedUser(user.getId(), user.getLogin(), user.getRole()));
        logger.info("User logged in: id={}, login={}, role={}", user.getId(), user.getLogin(), user.getRole());
        return new LoginResponse(token);
    }

    private void validateRegisterRequest(RegisterRequest request) {
        if (request == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (!StringUtils.hasText(request.login())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Login is required");
        }
        if (request.login().trim().length() < 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Login must contain at least 3 characters");
        }
        if (!StringUtils.hasText(request.password())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password is required");
        }
        if (request.password().length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must contain at least 6 characters");
        }
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getLogin(),
                user.getRole(),
                user.getEmail(),
                user.getPhone(),
                user.getTelegramChatId(),
                user.getCreatedAt()
        );
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
