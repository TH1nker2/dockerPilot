package com.dockerpilot.docker;

import com.github.dockerjava.api.model.Version;
import org.springframework.stereotype.Service;

@Service
public class DockerConnectionService {

    private final DockerClientFactory clientFactory;

    public DockerConnectionService(DockerClientFactory clientFactory) {
        this.clientFactory = clientFactory;
    }

    public DockerConnectionStatus status() {
        try {
            clientFactory.getClient().pingCmd().exec();
            Version version = clientFactory.getClient().versionCmd().exec();
            return DockerConnectionStatus.connected(version.getVersion(), version.getApiVersion());
        } catch (Exception ex) {
            return DockerConnectionStatus.unavailable(ex.getMessage());
        }
    }
}
