package com.dockerpilot.docker;

import com.dockerpilot.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/docker")
public class DockerConnectionController {

    private final DockerConnectionService connectionService;

    public DockerConnectionController(DockerConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @GetMapping("/connection")
    public ApiResponse<DockerConnectionStatus> connection() {
        return ApiResponse.ok(connectionService.status());
    }
}
