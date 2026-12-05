package com.dockerpilot.system;

import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.InfoCmd;
import com.github.dockerjava.api.model.Info;
import com.github.dockerjava.api.model.InfoRegistryConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RegistryMirrorServiceTest {
    private final DockerClientFactory factory = mock(DockerClientFactory.class);
    private final DockerClient client = mock(DockerClient.class);
    private final InfoCmd infoCommand = mock(InfoCmd.class);
    private final RegistryMirrorService service = new RegistryMirrorService(factory, "unix:///var/run/docker.sock");

    RegistryMirrorServiceTest() {
        when(factory.getClient()).thenReturn(client);
        when(client.infoCmd()).thenReturn(infoCommand);
    }

    @Test
    void preservesDaemonOrderAndReportsEmptyAsAvailable() {
        var mirrors = List.of("https://b.internal/", "https://a.internal/");
        var config = new InfoRegistryConfig().withMirrors(mirrors);
        when(infoCommand.exec()).thenReturn(new Info().withId("engine-id").withName("engine").withRegistryConfig(config));
        assertThat(service.read().mirrors()).containsExactlyElementsOf(mirrors);
        assertThat(service.read().engineId()).isEqualTo("engine-id");
        config.withMirrors(List.of());
        var empty = service.read();
        assertThat(empty.status()).isEqualTo(RegistryMirrorService.Status.AVAILABLE);
        assertThat(empty.mirrors()).isEmpty();
    }

    @Test
    void distinguishesUnsupportedAndUnreachableFromEmptyConfiguration() {
        when(infoCommand.exec()).thenReturn(new Info()).thenThrow(new IllegalStateException("disconnected"));
        var unsupported = service.read();
        assertThat(unsupported.status()).isEqualTo(RegistryMirrorService.Status.UNSUPPORTED);
        assertThat(unsupported.mirrors()).isNull();
        var unavailable = service.read();
        assertThat(unavailable.status()).isEqualTo(RegistryMirrorService.Status.UNREACHABLE);
        assertThat(unavailable.mirrors()).isNull();
    }
}
