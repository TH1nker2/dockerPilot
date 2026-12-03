package com.dockerpilot.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.security.JwtTokenProvider;
import com.dockerpilot.system.dto.ChangePasswordRequest;
import com.dockerpilot.system.dto.LoginRequest;
import com.dockerpilot.system.dto.LoginResponse;
import com.dockerpilot.system.entity.Admin;
import com.dockerpilot.system.mapper.AdminMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AuthService {

    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final int loginMaxFail;
    private final long lockMinutes;

    public AuthService(AdminMapper adminMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       @Value("${dockerpilot.security.login-max-fail}") int loginMaxFail,
                       @Value("${dockerpilot.security.lock-minutes}") long lockMinutes) {
        this.adminMapper = adminMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.loginMaxFail = loginMaxFail;
        this.lockMinutes = lockMinutes;
    }

    @Transactional
    public LoginResponse login(LoginRequest request) {
        Admin admin = adminMapper.selectOne(
                new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, request.getUsername()));
        if (admin == null) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        if (isLocked(admin)) {
            throw new BusinessException(ErrorCode.ACCOUNT_LOCKED);
        }
        if (!passwordEncoder.matches(request.getPassword(), admin.getPasswordHash())) {
            int failCount = admin.getLoginFailCount() == null ? 0 : admin.getLoginFailCount();
            admin.setLoginFailCount(failCount + 1);
            if (admin.getLoginFailCount() >= loginMaxFail) {
                admin.setLockedUntil(LocalDateTime.now().plusMinutes(lockMinutes).toString());
            }
            adminMapper.updateById(admin);
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
        admin.setLoginFailCount(0);
        admin.setLockedUntil(null);
        admin.setLastLoginAt(LocalDateTime.now().toString());
        adminMapper.updateById(admin);
        String token = tokenProvider.issue(admin.getUsername(), admin.getUpdatedAt());
        return new LoginResponse(token, admin.getUsername());
    }

    public void logout(String username) {
        // 无状态 JWT：登出由客户端丢弃令牌完成；此处仅作为审计/扩展点。
    }

    public String me(String username) {
        return username;
    }

    @Transactional
    public void changePassword(String username, ChangePasswordRequest request) {
        Admin admin = adminMapper.selectOne(
                new LambdaQueryWrapper<Admin>().eq(Admin::getUsername, username));
        if (admin == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(request.getOldPassword(), admin.getPasswordHash())) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED, "原密码错误");
        }
        admin.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        admin.setUpdatedAt(LocalDateTime.now().toString());
        admin.setLoginFailCount(0);
        admin.setLockedUntil(null);
        adminMapper.updateById(admin);
    }

    private boolean isLocked(Admin admin) {
        if (admin.getLockedUntil() == null || admin.getLockedUntil().isBlank()) {
            return false;
        }
        try {
            return LocalDateTime.parse(admin.getLockedUntil()).isAfter(LocalDateTime.now());
        } catch (Exception ex) {
            return false;
        }
    }
}
