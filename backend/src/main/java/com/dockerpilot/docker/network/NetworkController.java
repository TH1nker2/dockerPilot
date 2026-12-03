package com.dockerpilot.docker.network;

import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.docker.volume.ContainerRef;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/networks")
public class NetworkController {

    private final NetworkService networkService;

    public NetworkController(NetworkService networkService) {
        this.networkService = networkService;
    }

    @GetMapping
    public ApiResponse<List<NetworkListItem>> list(@RequestParam(required = false) String search) {
        return ApiResponse.ok(networkService.list(search));
    }

    @GetMapping("/{id}")
    public ApiResponse<NetworkDetail> detail(@PathVariable String id) {
        return ApiResponse.ok(networkService.detail(id));
    }

    @PostMapping
    public ApiResponse<String> create(@Valid @RequestBody NetworkCreateRequest request) {
        return ApiResponse.ok(networkService.create(request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@PathVariable String id) {
        networkService.remove(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{id}/containers")
    public ApiResponse<List<ContainerRef>> containers(@PathVariable String id) {
        return ApiResponse.ok(networkService.detail(id).containers());
    }

    @PostMapping("/{id}/connect")
    public ApiResponse<Void> connect(@PathVariable String id, @RequestParam String containerId) {
        networkService.connect(id, containerId);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/disconnect")
    public ApiResponse<Void> disconnect(@PathVariable String id, @RequestParam String containerId) {
        networkService.disconnect(id, containerId);
        return ApiResponse.ok(null);
    }
}
