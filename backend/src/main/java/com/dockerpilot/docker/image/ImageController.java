package com.dockerpilot.docker.image;

import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.docker.container.ContainerListItem;
import com.dockerpilot.task.entity.SysTask;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v1/images")
public class ImageController {

    private final ImageService imageService;

    public ImageController(ImageService imageService) {
        this.imageService = imageService;
    }

    @GetMapping
    public ApiResponse<PageResult<ImageListItem>> list(@RequestParam(required = false) String search,
                                                       @RequestParam(defaultValue = "1") int page,
                                                       @RequestParam(defaultValue = "20") int pageSize) {
        return ApiResponse.ok(imageService.list(search, page, pageSize));
    }

    @GetMapping("/{id}")
    public ApiResponse<ImageDetail> detail(@PathVariable String id) {
        return ApiResponse.ok(imageService.detail(id));
    }

    @PostMapping("/pull")
    public ApiResponse<Void> pull(@Valid @RequestBody ImageRefRequest request) {
        imageService.pull(request.getRepository(), request.getTag());
        return ApiResponse.ok(null);
    }

    @PostMapping("/tag")
    public ApiResponse<Void> tag(@Valid @RequestBody ImageTagRequest request) {
        imageService.tag(request.getImageId(), request.getRepository(), request.getTag());
        return ApiResponse.ok(null);
    }

    @PostMapping("/push")
    public ApiResponse<Void> push(@Valid @RequestBody ImageRefRequest request) {
        imageService.push(request.getRepository(), request.getTag());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> remove(@PathVariable String id,
                                    @RequestParam(defaultValue = "false") boolean force) {
        imageService.remove(id, force);
        return ApiResponse.ok(null);
    }

    @GetMapping("/{id}/containers")
    public ApiResponse<List<ContainerListItem>> containers(@PathVariable String id) {
        return ApiResponse.ok(imageService.containersUsing(id));
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<SysTask> importImage(@RequestParam("file") MultipartFile file) throws IOException {
        return ApiResponse.ok(imageService.importImage(file));
    }

    @PostMapping("/export")
    public ApiResponse<SysTask> export(@Valid @RequestBody ImageExportRequest request) {
        return ApiResponse.ok(imageService.exportImages(request.getImages()));
    }

    @PostMapping(value = "/build", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<SysTask> build(@RequestParam("file") MultipartFile file,
                                      @RequestParam String tag,
                                      @RequestParam(required = false) String dockerfile) throws IOException {
        return ApiResponse.ok(imageService.buildImage(file, tag, dockerfile));
    }

    @GetMapping("/export/{taskId}/download")
    public ResponseEntity<Resource> download(@PathVariable Long taskId) throws IOException {
        return imageService.download(taskId);
    }
}
