package com.dockerpilot.system;

import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.model.Info;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class RegistryMirrorService {
    private static final Logger log = LoggerFactory.getLogger(RegistryMirrorService.class);
    private final DockerClientFactory clients;
    private final String endpoint;

    public RegistryMirrorService(DockerClientFactory clients, @Value("${dockerpilot.docker.host}") String endpoint) {
        this.clients = clients;
        this.endpoint = endpoint;
    }

    public MirrorState read() {
        Info info;
        try {
            info = clients.getClient().infoCmd().exec();
        } catch (RuntimeException error) {
            log.debug("Could not read Docker Engine registry mirrors", error);
            return new MirrorState(Status.UNREACHABLE, endpoint, null, null, null, Instant.now(), null);
        }
        var registry = info.getRegistryConfig();
        Object mirrors = registry == null ? null : registry.getMirrors();
        if (!(mirrors instanceof List<?> list) || !list.stream().allMatch(String.class::isInstance)) {
            return state(Status.UNSUPPORTED, info, null);
        }
        return state(Status.AVAILABLE, info, list.stream().map(String.class::cast).toList());
    }

    private MirrorState state(Status status, Info info, List<String> mirrors) {
        return new MirrorState(status, endpoint, info.getId(), info.getName(), info.getOperatingSystem(),
                Instant.now(), mirrors);
    }

    public enum Status {
        AVAILABLE, UNREACHABLE, UNSUPPORTED
    }

    public record MirrorState(Status status, String endpoint, String engineId, String engineName,
                              String operatingSystem, Instant checkedAt, List<String> mirrors) {
    }
}
