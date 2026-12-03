package com.dockerpilot.system;

import com.dockerpilot.system.entity.Admin;
import com.dockerpilot.system.mapper.AdminMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

@Component
public class AdminInitializer implements CommandLineRunner {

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
            initialPassword = "admin123";
        }
        Admin admin = new Admin();
        admin.setUsername(adminUsername);
        admin.setPasswordHash(passwordEncoder.encode(initialPassword));
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        admin.setLoginFailCount(0);
        adminMapper.insert(admin);
    }
}
