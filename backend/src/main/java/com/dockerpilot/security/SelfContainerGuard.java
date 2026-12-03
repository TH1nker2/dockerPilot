package com.dockerpilot.security;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;

@Component
public class SelfContainerGuard {

    private static final Logger log = LoggerFactory.getLogger(SelfContainerGuard.class);
    private static final int MIN_ID_LENGTH = 12;

    private final String configuredId;
    private final String configuredName;
    private final String composeProject;
    private final Set<String> selfIds = new LinkedHashSet<>();
    private String selfName;

    public SelfContainerGuard(@Value("${dockerpilot.self.container-id:}") String configuredId,
                              @Value("${dockerpilot.self.container-name:}") String configuredName,
                              @Value("${dockerpilot.self.compose-project:}") String composeProject) {
        this.configuredId = configuredId;
        this.configuredName = configuredName;
        this.composeProject = composeProject;
        this.selfName = configuredName;
    }

    @PostConstruct
    public void init() {
        addId(configuredId);
        addId(System.getenv("HOSTNAME"));
        try {
            if (Files.exists(Path.of("/etc/hostname"))) {
                addId(Files.readString(Path.of("/etc/hostname"), StandardCharsets.UTF_8).trim());
            }
        } catch (Exception ignored) {
            // 非 Linux 或不可读时忽略
        }
        if (selfName == null || selfName.isBlank()) {
            selfName = System.getenv("DOCKERPILOT_SELF_CONTAINER_NAME");
        }
        log.info("Self-container guard initialized: ids={}, name={}, composeProject={}",
                selfIds, selfName, composeProject);
    }

    public void assertNotSelf(String idOrName) {
        if (isSelf(idOrName)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "禁止操作 DockerPilot 自身容器");
        }
    }

    public void assertNotSelfCompose(String projectName) {
        if (projectName != null && !projectName.isBlank()
                && composeProject != null && !composeProject.isBlank()
                && composeProject.equalsIgnoreCase(projectName)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "禁止操作 DockerPilot 自身 Compose 项目");
        }
    }

    public boolean isSelf(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String candidate = value.startsWith("/") ? value.substring(1) : value;
        if (selfName != null && !selfName.isBlank() && selfName.equalsIgnoreCase(candidate)) {
            return true;
        }
        for (String id : selfIds) {
            if (id == null || id.isBlank()) {
                continue;
            }
            String a = candidate.toLowerCase();
            String b = id.toLowerCase();
            int minLength = Math.min(a.length(), b.length());
            if (minLength >= MIN_ID_LENGTH && (a.startsWith(b) || b.startsWith(a))) {
                return true;
            }
        }
        return false;
    }

    public String describe() {
        return "ids=" + selfIds + ", name=" + selfName + ", composeProject=" + composeProject;
    }

    private void addId(String value) {
        if (value != null && !value.isBlank()) {
            selfIds.add(value.trim());
        }
    }
}
