package ru.promo.otp.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.promo.otp.dto.GenerateOtpRequest;
import ru.promo.otp.dto.GenerateOtpResponse;
import ru.promo.otp.dto.ValidateOtpRequest;
import ru.promo.otp.dto.ValidateOtpResponse;
import ru.promo.otp.security.AuthInterceptor;
import ru.promo.otp.security.AuthenticatedUser;
import ru.promo.otp.service.OtpService;

@RestController
@RequestMapping("/api/user/otp")
public class OtpController {
    private final OtpService otpService;

    public OtpController(OtpService otpService) {
        this.otpService = otpService;
    }

    @PostMapping("/generate")
    public GenerateOtpResponse generate(@RequestBody GenerateOtpRequest request,
                                        HttpServletRequest httpServletRequest) {
        return otpService.generate(currentUser(httpServletRequest), request);
    }

    @PostMapping("/validate")
    public ValidateOtpResponse validate(@RequestBody ValidateOtpRequest request,
                                        HttpServletRequest httpServletRequest) {
        return otpService.validate(currentUser(httpServletRequest), request);
    }

    private AuthenticatedUser currentUser(HttpServletRequest request) {
        return (AuthenticatedUser) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTR);
    }
}
