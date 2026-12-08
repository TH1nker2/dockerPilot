package com.dockerpilot.security;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.exception.DockerException;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Container;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

@Component
public class SelfContainerGuard {

    private static final String INSTANCE_LABEL = "io.dockerpilot.instance";
    private static final String COMPOSE_LABEL = "com.docker.compose.project";
    private static final Pattern CONTAINER_ID = Pattern.compile("[0-9a-f]{12,64}");

    private final DockerClientFactory clientFactory;
    private final String configuredId;
    private final String configuredName;
    private final String composeProject;
    private final String instanceLabel;
    private final String hostname = System.getenv("HOSTNAME");

    public SelfContainerGuard(DockerClientFactory clientFactory,
                              @Value("${dockerpilot.self.container-id:}") String configuredId,
                              @Value("${dockerpilot.self.container-name:}") String configuredName,
                              @Value("${dockerpilot.self.compose-project:}") String composeProject,
                              @Value("${dockerpilot.self.instance-label:}") String instanceLabel) {
        this.clientFactory = clientFactory;
        this.configuredId = configuredId;
        this.configuredName = configuredName;
        this.composeProject = composeProject;
        this.instanceLabel = instanceLabel;
    }

    public boolean isSelf(Container container) {
        if (matchesId(container.getId(), configuredId)
                || (!instanceLabel.isBlank() && instanceLabel.equals(labels(container).get(INSTANCE_LABEL)))) {
            return true;
        }
        if (!configuredName.isBlank() && container.getNames() != null) {
            for (String name : container.getNames()) {
                if (configuredName.equals(name) || ("/" + configuredName).equals(name)) return true;
            }
        }
        return !configured() && matchesId(container.getId(), hostname);
    }

    public String assertNotSelf(String idOrName) {
        List<Container> self = resolveSelf();
        try {
            String targetId = clientFactory.getClient().inspectContainerCmd(idOrName).exec().getId();
            if (self.stream().anyMatch(container -> container.getId().equals(targetId))) {
                throw new BusinessException(ErrorCode.FORBIDDEN, "禁止操作 DockerPilot 自身容器");
            }
            return targetId;
        } catch (NotFoundException ex) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        } catch (DockerException ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE);
        }
    }

    public void assertNotSelfCompose(String projectName) {
        List<Container> self = resolveSelf();
        if (projectName != null && !projectName.isBlank()
                && (projectName.equalsIgnoreCase(composeProject) || self.stream()
                    .anyMatch(container -> projectName.equalsIgnoreCase(labels(container).get(COMPOSE_LABEL))))) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "禁止操作 DockerPilot 自身 Compose 项目");
        }
    }

    private List<Container> resolveSelf() {
        if (!configured() && (hostname == null || !CONTAINER_ID.matcher(hostname).matches())) {
            return List.of();
        }
        List<Container> matches;
        try {
            matches = clientFactory.getClient().listContainersCmd().exec().stream().filter(this::isSelf).toList();
        } catch (RuntimeException ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE);
        }
        if (configured() && matches.isEmpty()) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无法确认 DockerPilot 自身容器");
        }
        return matches;
    }

    private boolean configured() {
        return !configuredId.isBlank() || !configuredName.isBlank()
                || !instanceLabel.isBlank() || !composeProject.isBlank();
    }

    private static Map<String, String> labels(Container container) {
        return container.getLabels() == null ? Map.of() : container.getLabels();
    }

    private static boolean matchesId(String fullId, String candidate) {
        return fullId != null && candidate != null && CONTAINER_ID.matcher(candidate).matches()
                && fullId.startsWith(candidate);
    }
}
