package ru.promo.otp.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.promo.otp.dto.ApiMessageResponse;
import ru.promo.otp.dto.UpdateOtpConfigRequest;
import ru.promo.otp.dto.UserResponse;
import ru.promo.otp.model.OtpConfig;
import ru.promo.otp.service.OtpConfigService;
import ru.promo.otp.service.UserService;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private static final Logger logger = LoggerFactory.getLogger(AdminController.class);

    private final OtpConfigService otpConfigService;
    private final UserService userService;

    public AdminController(OtpConfigService otpConfigService, UserService userService) {
        this.otpConfigService = otpConfigService;
        this.userService = userService;
    }

    @GetMapping("/otp-config")
    public OtpConfig getConfig() {
        return otpConfigService.getConfig();
    }

    @PutMapping("/otp-config")
    public OtpConfig updateConfig(@RequestBody UpdateOtpConfigRequest request) {
        return otpConfigService.updateConfig(request);
    }

    @GetMapping("/users")
    public List<UserResponse> getRegularUsers() {
        return userService.getRegularUsers();
    }

    @DeleteMapping("/users/{id}")
    public ApiMessageResponse deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        logger.info("Deleted user by admin: userId={}", id);
        return new ApiMessageResponse("User deleted");
    }
}
