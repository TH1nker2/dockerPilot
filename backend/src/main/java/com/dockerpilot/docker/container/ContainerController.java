package com.dockerpilot.docker.container;

import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.common.PageResult;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/containers")
public class ContainerController {

    private final ContainerService containerService;

    public ContainerController(ContainerService containerService) {
        this.containerService = containerService;
    }

    @GetMapping
    public ApiResponse<PageResult<ContainerListItem>> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(containerService.list(search, status, page, pageSize));
    }

    @PostMapping
    public ApiResponse<Map<String, String>> create(@Valid @RequestBody ContainerCreateRequest request) {
        String id = containerService.create(request);
        return ApiResponse.ok(Map.of("id", id));
    }

    @GetMapping("/{id}")
    public ApiResponse<ContainerDetail> inspect(@PathVariable String id) {
        return ApiResponse.ok(containerService.inspect(id));
    }

    @PostMapping("/{id}/start")
    public ApiResponse<Void> start(@PathVariable String id) {
        containerService.start(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/stop")
    public ApiResponse<Void> stop(@PathVariable String id) {
        containerService.stop(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/restart")
    public ApiResponse<Void> restart(@PathVariable String id) {
        containerService.restart(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/pause")
    public ApiResponse<Void> pause(@PathVariable String id) {
        containerService.pause(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/resume")
    public ApiResponse<Void> resume(@PathVariable String id) {
        containerService.unpause(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/kill")
    public ApiResponse<Void> kill(@PathVariable String id) {
        containerService.kill(id);
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@PathVariable String id,
                                    @RequestParam(defaultValue = "false") boolean force) {
        containerService.remove(id, force);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/rename")
    public ApiResponse<Void> rename(@PathVariable String id, @RequestParam String name) {
        containerService.rename(id, name);
        return ApiResponse.ok(null);
    }

    @GetMapping(value = "/{id}/logs", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter logs(@PathVariable String id,
                           @RequestParam(required = false) Integer tail,
                           @RequestParam(defaultValue = "true") boolean timestamps) {
        return containerService.streamLogs(id, tail, timestamps);
    }

    @GetMapping(value = "/{id}/logs/download", produces = MediaType.TEXT_PLAIN_VALUE)
    public String downloadLogs(@PathVariable String id,
                               @RequestParam(required = false) Integer tail) {
        return containerService.downloadLogs(id, tail);
    }
}
