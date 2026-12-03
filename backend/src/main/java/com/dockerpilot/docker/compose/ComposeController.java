package com.dockerpilot.docker.compose;

import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.docker.compose.dto.ComposeProjectDetail;
import com.dockerpilot.docker.compose.dto.ComposeProjectRequest;
import com.dockerpilot.docker.compose.dto.ComposeValidateResult;
import com.dockerpilot.docker.compose.dto.ComposeVersionSummary;
import com.dockerpilot.docker.compose.entity.ComposeProject;
import com.dockerpilot.docker.compose.entity.ComposeVersion;
import com.dockerpilot.docker.compose.ComposeService.ExternalProject;
import com.dockerpilot.docker.container.ContainerListItem;
import com.dockerpilot.task.entity.SysTask;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/compose/projects")
public class ComposeController {

    private final ComposeService composeService;

    public ComposeController(ComposeService composeService) {
        this.composeService = composeService;
    }

    @GetMapping
    public ApiResponse<PageResult<ComposeProject>> list(@RequestParam(required = false) String search,
                                                        @RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(composeService.list(search, page, pageSize));
    }

    @GetMapping("/external")
    public ApiResponse<List<ExternalProject>> external() {
        return ApiResponse.ok(composeService.externalProjects());
    }

    @PostMapping("/import-dir")
    public ApiResponse<ComposeProject> importDirectory(@RequestParam String name,
                                                       @RequestParam String dir) {
        return ApiResponse.ok(composeService.importDirectory(name, dir));
    }

    @PostMapping
    public ApiResponse<ComposeProject> create(@Valid @RequestBody ComposeProjectRequest request) {
        return ApiResponse.ok(composeService.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<ComposeProjectDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(composeService.detail(id));
    }

    @PutMapping("/{id}")
    public ApiResponse<ComposeProject> update(@PathVariable Long id,
                                              @Valid @RequestBody ComposeProjectRequest request) {
        return ApiResponse.ok(composeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id,
                                    @RequestParam(defaultValue = "false") boolean removeVolumes,
                                    @RequestParam(defaultValue = "false") boolean deleteFiles) {
        composeService.delete(id, removeVolumes, deleteFiles);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/validate")
    public ApiResponse<ComposeValidateResult> validate(@PathVariable Long id) {
        return ApiResponse.ok(composeService.validate(id));
    }

    @PostMapping("/{id}/up")
    public ApiResponse<SysTask> up(@PathVariable Long id) {
        return ApiResponse.ok(composeService.up(id));
    }

    @PostMapping("/{id}/stop")
    public ApiResponse<Void> stop(@PathVariable Long id) {
        composeService.stop(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/restart")
    public ApiResponse<Void> restart(@PathVariable Long id) {
        composeService.restart(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/down")
    public ApiResponse<SysTask> down(@PathVariable Long id,
                                     @RequestParam(defaultValue = "false") boolean removeVolumes) {
        return ApiResponse.ok(composeService.down(id, removeVolumes));
    }

    @GetMapping("/{id}/logs")
    public ApiResponse<String> logs(@PathVariable Long id,
                                    @RequestParam(defaultValue = "200") int tail) {
        return ApiResponse.ok(composeService.logs(id, tail));
    }

    @GetMapping("/{id}/containers")
    public ApiResponse<List<ContainerListItem>> containers(@PathVariable Long id) {
        return ApiResponse.ok(composeService.containers(id));
    }

    @GetMapping("/{id}/versions")
    public ApiResponse<List<ComposeVersionSummary>> versions(@PathVariable Long id) {
        return ApiResponse.ok(composeService.listVersions(id));
    }

    @GetMapping("/{id}/versions/{versionNo}")
    public ApiResponse<ComposeVersion> version(@PathVariable Long id, @PathVariable Integer versionNo) {
        return ApiResponse.ok(composeService.getVersion(id, versionNo));
    }

    @PostMapping("/{id}/versions/{versionNo}/restore")
    public ApiResponse<ComposeProjectDetail> restore(@PathVariable Long id, @PathVariable Integer versionNo) {
        return ApiResponse.ok(composeService.restore(id, versionNo));
    }
}
