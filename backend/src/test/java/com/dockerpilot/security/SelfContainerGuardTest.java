package com.dockerpilot.security;

import com.dockerpilot.common.BusinessException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelfContainerGuardTest {

    private final SelfContainerGuard guard = new SelfContainerGuard(
            "6de80add8d9632304c5fa673d76b5022036c1eea466bb7f5a6472042d04bdcbd",
            "docker-pilot",
            "docker-pilot");

    @Test
    void identifiesSelfContainerByIdNameAndComposeProject() {
        guard.init();
        assertTrue(guard.isSelf("6de80add8d96"));
        assertTrue(guard.isSelf("/docker-pilot"));
        assertFalse(guard.isSelf("some-other-container"));
        assertThrows(BusinessException.class, () -> guard.assertNotSelf("docker-pilot"));
        assertThrows(BusinessException.class, () -> guard.assertNotSelfCompose("docker-pilot"));
    }
}
