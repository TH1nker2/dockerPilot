package com.dockerpilot.system;

import com.dockerpilot.system.entity.Admin;
import com.dockerpilot.system.mapper.AdminMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Component
public class AdminInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInitializer.class);
    private static final String PASSWORD_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789";

    private final AdminMapper adminMapper;
    private final PasswordEncoder passwordEncoder;
    private final String dataDir;
    private final String adminUsername;
    private final String adminPassword;

    public AdminInitializer(AdminMapper adminMapper,
                            PasswordEncoder passwordEncoder,
                            @Value("${dockerpilot.data-dir}") String dataDir,
                            @Value("${dockerpilot.security.admin-username}") String adminUsername,
                            @Value("${dockerpilot.security.admin-password}") String adminPassword) {
        this.adminMapper = adminMapper;
        this.passwordEncoder = passwordEncoder;
        this.dataDir = dataDir;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) throws Exception {
        Files.createDirectories(Path.of(dataDir));
        Long count = adminMapper.selectCount(null);
        if (count != null && count > 0) {
            return;
        }
        String now = LocalDateTime.now().toString();
        String initialPassword = adminPassword;
        if (initialPassword == null || initialPassword.isBlank()) {
            initialPassword = generatePassword();
            log.warn("ADMIN_PASSWORD 未配置，已生成初始管理员密码：{}（请登录后立即修改）", initialPassword);
        }
        Admin admin = new Admin();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(initialPassword));
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin.setLoginFailCount(0);
        adminMapper.insert(admin);
    }

    private String generatePassword() {
        SecureRandom random = new SecureRandom();
        StringBuilder builder = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            builder.append(PASSWORD_CHARS.charAt(random.nextInt(PASSWORD_CHARS.length())));
        }
        return builder.toString();
    }
}
