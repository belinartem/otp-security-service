package ru.promo.otp.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import ru.promo.otp.dao.UserDao;
import ru.promo.otp.dto.UserResponse;
import ru.promo.otp.exception.ApiException;
import ru.promo.otp.model.Role;
import ru.promo.otp.model.User;

import java.util.List;

@Service
public class UserService {
    private final UserDao userDao;

    public UserService(UserDao userDao) {
        this.userDao = userDao;
    }

    public List<UserResponse> getRegularUsers() {
        return userDao.findAllNonAdmins().stream()
                .map(this::toResponse)
                .toList();
    }

    public User getById(Long id) {
        return userDao.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    public void deleteUser(Long id) {
        User user = userDao.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Administrator cannot be deleted through users API");
        }
        userDao.deleteById(id);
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
}
