package com.dockerpilot.security;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.model.Container;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SelfContainerGuardTest {

    private static final String SELF_ID = "6de80add8d9632304c5fa673d76b5022036c1eea466bb7f5a6472042d04bdcbd";
    private static final String OTHER_ID = "d".repeat(64);
    private final DockerClient client = mock(DockerClient.class, RETURNS_DEEP_STUBS);
    private final DockerClientFactory factory = mock(DockerClientFactory.class);

    SelfContainerGuardTest() {
        when(factory.getClient()).thenReturn(client);
    }

    @Test
    void blocksAllAliasesAndTheComposeProjectWhenHostnameIsNotTheContainerId() {
        Container self = mock(Container.class);
        when(self.getId()).thenReturn(SELF_ID);
        when(self.getNames()).thenReturn(new String[]{"/docker-pilot"});
        when(self.getLabels()).thenReturn(Map.of("com.docker.compose.project", "pilot-stack"));
        when(client.listContainersCmd().exec()).thenReturn(List.of(self));
        SelfContainerGuard guard = new SelfContainerGuard(factory, "", "docker-pilot", "", "");

        for (String alias : List.of(SELF_ID, SELF_ID.substring(0, 12), "docker-pilot")) {
            target(alias, SELF_ID);
            assertEquals(ErrorCode.FORBIDDEN,
                    assertThrows(BusinessException.class, () -> guard.assertNotSelf(alias)).getErrorCode());
        }
        assertThrows(BusinessException.class, () -> guard.assertNotSelfCompose("pilot-stack"));
        guard.assertNotSelfCompose("other-stack");
        target("other", OTHER_ID);
        assertEquals(OTHER_ID, guard.assertNotSelf("other"));
    }

    @Test
    void usesTheDeploymentLabelAfterContainerReplacement() {
        Container replacement = mock(Container.class);
        when(replacement.getId()).thenReturn(OTHER_ID);
        when(replacement.getLabels()).thenReturn(Map.of("io.dockerpilot.instance", "local-pilot"));
        when(client.listContainersCmd().exec()).thenReturn(List.of(replacement));
        SelfContainerGuard guard = new SelfContainerGuard(factory, SELF_ID, "", "", "local-pilot");

        assertTrue(guard.isSelf(replacement));
        target(OTHER_ID, OTHER_ID);
        assertThrows(BusinessException.class, () -> guard.assertNotSelf(OTHER_ID));
    }

    @Test
    void blocksChangesWhenConfiguredIdentityCannotBeResolved() {
        when(client.listContainersCmd().exec()).thenReturn(List.of());
        SelfContainerGuard guard = new SelfContainerGuard(factory, "", "docker-pilot", "", "local-pilot");

        assertEquals(ErrorCode.FORBIDDEN,
                assertThrows(BusinessException.class, () -> guard.assertNotSelf("other")).getErrorCode());
        assertThrows(BusinessException.class, () -> guard.assertNotSelfCompose("other-stack"));
    }

    private void target(String alias, String id) {
        InspectContainerResponse response = mock(InspectContainerResponse.class);
        when(response.getId()).thenReturn(id);
        when(client.inspectContainerCmd(alias).exec()).thenReturn(response);
    }
}
