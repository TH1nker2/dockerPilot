package com.dockerpilot.system;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.system.dto.ChangePasswordRequest;
import com.dockerpilot.system.dto.LoginRequest;
import com.dockerpilot.system.entity.Admin;
import com.dockerpilot.system.mapper.AdminMapper;
import com.dockerpilot.system.service.AuthService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class AuthServiceTest {

    @Autowired
    private AuthService authService;
    @Autowired
    private AdminMapper adminMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        adminMapper.delete(null);
        String now = LocalDateTime.now().toString();
        Admin admin = new Admin();
        admin.setUsername("admin");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin.setLoginFailCount(0);
        adminMapper.insert(admin);
    }

    @Test
    void loginSucceedsWithCorrectPasswordAndFailsWithWrongPassword() {
        assertNotNull(authService.login(login("admin", "admin123")).getToken());
        assertThrows(BusinessException.class, () -> authService.login(login("admin", "wrong-password")));
    }

    @Test
    void changePasswordInvalidatesOldPassword() {
        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("admin123");
        request.setNewPassword("newPassword123");
        authService.changePassword("admin", request);

        assertThrows(BusinessException.class, () -> authService.login(login("admin", "admin123")));
        assertNotNull(authService.login(login("admin", "newPassword123")).getToken());
    }

    private LoginRequest login(String username, String password) {
        LoginRequest request = new LoginRequest();
        request.setUsername(username);
        request.setPassword(password);
        return request;
    }
}
