package ru.promo.otp.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import ru.promo.otp.model.Role;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    public static final String CURRENT_USER_ATTR = "currentUser";
    private static final Logger logger = LoggerFactory.getLogger(AuthInterceptor.class);

    private final JwtService jwtService;

    public AuthInterceptor(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();

        if (path.startsWith("/api/auth") || path.equals("/error")) {
            return true;
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Missing Authorization header\"}");
            return false;
        }

        try {
            String token = authHeader.substring("Bearer ".length());
            AuthenticatedUser user = jwtService.parseAndValidate(token);

            if (path.startsWith("/api/admin") && user.role() != Role.ADMIN) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"message\":\"Admin role required\"}");
                return false;
            }

            if (path.startsWith("/api/user") && user.role() != Role.USER) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json;charset=UTF-8");
                response.getWriter().write("{\"message\":\"User role required\"}");
                return false;
            }

            request.setAttribute(CURRENT_USER_ATTR, user);
            return true;
        } catch (Exception e) {
            logger.warn("JWT validation failed for {} {}: {}", request.getMethod(), path, e.getMessage());
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"message\":\"Invalid or expired token\"}");
            return false;
        }
    }
}
