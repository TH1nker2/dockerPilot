package com.dockerpilot.docker.volume;

import com.dockerpilot.common.ApiResponse;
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
@RequestMapping("/api/v1/volumes")
public class VolumeController {

    private final VolumeService volumeService;

    public VolumeController(VolumeService volumeService) {
        this.volumeService = volumeService;
    }

    @GetMapping
    public ApiResponse<List<VolumeListItem>> list(@RequestParam(required = false) String search) {
        return ApiResponse.ok(volumeService.list(search));
    }

    @GetMapping("/{name}")
    public ApiResponse<VolumeDetail> detail(@PathVariable String name) {
        return ApiResponse.ok(volumeService.detail(name));
    }

    @PostMapping
    public ApiResponse<String> create(@Valid @RequestBody VolumeCreateRequest request) {
        return ApiResponse.ok(volumeService.create(request));
    }

    @DeleteMapping("/{name}")
    public ApiResponse<Void> remove(@PathVariable String name,
                                    @RequestParam(defaultValue = "false") boolean force) {
        volumeService.remove(name, force);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{name}/containers")
    public ApiResponse<List<ContainerRef>> containers(@PathVariable String name) {
        return ApiResponse.ok(volumeService.containersUsing(name));
    }
}
