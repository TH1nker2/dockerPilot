package com.dockerpilot.docker;

import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.core.DefaultDockerClientConfig;
import com.github.dockerjava.core.DockerClientImpl;
import com.github.dockerjava.httpclient5.ApacheDockerHttpClient;
import com.github.dockerjava.transport.DockerHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DockerClientFactory {

    private final String dockerHost;
    private volatile DockerClient client;

    public DockerClientFactory(@Value("${dockerpilot.docker.host}") String dockerHost) {
        this.dockerHost = dockerHost;
    }

    public DockerClient getClient() {
        DockerClient local = client;
        if (local == null) {
            synchronized (this) {
                local = client;
                if (local == null) {
                    DefaultDockerClientConfig config = DefaultDockerClientConfig.createDefaultConfigBuilder()
                            .withDockerHost(dockerHost)
                            .build();
                    DockerHttpClient httpClient = new ApacheDockerHttpClient.Builder()
                            .dockerHost(config.getDockerHost())
                            .sslConfig(config.getSSLConfig())
                            .build();
                    local = DockerClientImpl.getInstance(config, httpClient);
                    client = local;
                }
            }
        }
        return local;
    }
}
