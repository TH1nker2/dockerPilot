package com.dockerpilot.docker.image;

import com.dockerpilot.audit.AuditService;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.docker.container.ContainerListItem;
import com.dockerpilot.docker.container.ContainerService;
import com.dockerpilot.task.TaskService;
import com.dockerpilot.task.entity.SysTask;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.BuildImageCmd;
import com.github.dockerjava.api.command.InspectImageResponse;
import com.github.dockerjava.api.command.SaveImagesCmd;
import com.github.dockerjava.api.exception.DockerException;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Image;
import com.github.dockerjava.api.model.BuildResponseItem;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class ImageService {

    private final DockerClientFactory clientFactory;
    private final TaskService taskService;
    private final ContainerService containerService;
    private final AuditService auditService;
    private final Path exportsDir;
    private final Path tempDir;

    public ImageService(DockerClientFactory clientFactory,
                        TaskService taskService,
                        ContainerService containerService,
                        AuditService auditService,
                        @Value("${dockerpilot.data-dir}") String dataDir) {
        this.clientFactory = clientFactory;
        this.taskService = taskService;
        this.containerService = containerService;
        this.auditService = auditService;
        this.exportsDir = Path.of(dataDir, "exports").toAbsolutePath().normalize();
        this.tempDir = Path.of(dataDir, "temp").toAbsolutePath().normalize();
    }

    public PageResult<ImageListItem> list(String search, int page, int pageSize) {
        List<Image> images = run(() -> clientFactory.getClient().listImagesCmd().exec());
        Map<String, Integer> containerCounts = images.isEmpty() ? Map.of() : containerService.countByImage();
        List<ImageListItem> items = new ArrayList<>();
        for (Image image : images) {
            List<String> repoTags = image.getRepoTags() == null ? List.of() : Arrays.asList(image.getRepoTags());
            if (search != null && !search.isBlank()) {
                String s = search.toLowerCase();
                boolean hit = (image.getId() != null && image.getId().toLowerCase().contains(s))
                        || repoTags.stream().anyMatch(tag -> tag.toLowerCase().contains(s));
                if (!hit) {
                    continue;
                }
            }
            ImageListItem item = new ImageListItem();
            item.setId(image.getId());
            item.setRepoTags(repoTags);
            item.setRepoDigests(image.getRepoDigests() == null ? List.of() : Arrays.asList(image.getRepoDigests()));
            item.setSize(image.getSize());
            item.setCreated(image.getCreated());
            item.setContainers(containerCounts.getOrDefault(image.getId(), 0));
            items.add(item);
        }
        int total = items.size();
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 200);
        int from = Math.min((safePage - 1) * safePageSize, total);
        int to = Math.min(from + safePageSize, total);
        return new PageResult<>(items.subList(from, to), total, safePage, safePageSize);
    }

    public ImageDetail detail(String id) {
        InspectImageResponse response = run(() -> clientFactory.getClient().inspectImageCmd(id).exec());
        ImageDetail detail = new ImageDetail();
        detail.setId(response.getId());
        detail.setRepoTags(response.getRepoTags());
        detail.setRepoDigests(response.getRepoDigests());
        detail.setSize(response.getSize());
        detail.setCreated(response.getCreated());
        detail.setOs(response.getOs());
        detail.setAuthor(response.getAuthor());
        if (response.getConfig() != null) {
            detail.setCmd(response.getConfig().getCmd() == null
                    ? List.of() : Arrays.asList(response.getConfig().getCmd()));
            detail.setEnv(response.getConfig().getEnv() == null
                    ? List.of() : Arrays.asList(response.getConfig().getEnv()));
        }
        return detail;
    }

    public void pull(String repository, String tag) {
        String useTag = isBlank(tag) ? "latest" : tag;
        auditService.auditVoid("image", "pull", repository + ":" + useTag, null,
                () -> runVoid(() -> clientFactory.getClient()
                        .pullImageCmd(repository)
                        .withTag(useTag)
                        .start()
                        .awaitCompletion()));
    }

    public void tag(String imageId, String repository, String tag) {
        String useTag = isBlank(tag) ? "latest" : tag;
        auditService.auditVoid("image", "tag", imageId, "repository=" + repository + ",tag=" + useTag,
                () -> runVoid(() -> clientFactory.getClient()
                        .tagImageCmd(imageId, repository, useTag)
                        .withForce(true)
                        .exec()));
    }

    public void push(String repository, String tag) {
        String useTag = isBlank(tag) ? "latest" : tag;
        auditService.auditVoid("image", "push", repository + ":" + useTag, null,
                () -> runVoid(() -> clientFactory.getClient()
                        .pushImageCmd(repository)
                        .withTag(useTag)
                        .start()
                        .awaitCompletion()));
    }

    public void remove(String id, boolean force) {
        auditService.auditVoid("image", "remove", id, "force=" + force,
                () -> runVoid(() -> clientFactory.getClient()
                        .removeImageCmd(id)
                        .withForce(force)
                        .exec()));
    }

    public List<ContainerListItem> containersUsing(String imageId) {
        return containerService.listByImage(imageId);
    }

    public SysTask importImage(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择镜像文件");
        }
        validateTar(file);
        String filename = file.getOriginalFilename() == null ? "image.tar" : file.getOriginalFilename();
        SysTask task = taskService.create("IMAGE_IMPORT", "导入镜像: " + filename, filename);
        auditService.record("image", "import", filename, "taskId=" + task.getId(), "ACCEPTED", null, 0);
        Path target = tempDir.resolve("import-" + task.getId() + ".tar");
        file.transferTo(target);
        taskService.runAsync(task.getId(), context -> {
            context.progress(10, "文件上传完成，开始导入");
            try (InputStream in = Files.newInputStream(target)) {
                clientFactory.getClient().loadImageCmd(in).exec();
            } finally {
                Files.deleteIfExists(target);
            }
            context.progress(90, "镜像导入完成");
        });
        return task;
    }

    private void validateTar(MultipartFile file) throws IOException {
        if (file.getSize() < 512) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不是有效的 Docker 镜像 TAR");
        }
        try (InputStream in = file.getInputStream()) {
            in.skipNBytes(257);
            byte[] magic = in.readNBytes(5);
            if (!"ustar".equals(new String(magic, StandardCharsets.US_ASCII))) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "文件不是有效的 Docker 镜像 TAR");
            }
        }
    }

    public SysTask exportImages(List<String> images) {
        if (images == null || images.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要导出的镜像");
        }
        SysTask task = taskService.create("IMAGE_EXPORT", "导出镜像 (" + images.size() + ")", String.join(",", images));
        auditService.record("image", "export", String.join(",", images),
                "taskId=" + task.getId(), "ACCEPTED", null, 0);
        long estimatedSize = estimateSize(images);
        taskService.runAsync(task.getId(), context -> {
            SaveImagesCmd command = clientFactory.getClient().saveImagesCmd();
            for (String image : images) {
                String[] nameAndTag = splitRef(image);
                command.withImage(nameAndTag[0], nameAndTag[1]);
            }
            Path output = exportsDir.resolve("export-" + task.getId() + ".tar");
            try (InputStream in = command.exec(); OutputStream os = Files.newOutputStream(output)) {
                byte[] buffer = new byte[64 * 1024];
                long written = 0;
                int lastProgress = 0;
                int length;
                while ((length = in.read(buffer)) >= 0) {
                    context.checkCancelled();
                    os.write(buffer, 0, length);
                    written += length;
                    if (estimatedSize > 0) {
                        int progress = Math.min(92, 10 + (int) (written * 82 / estimatedSize));
                        if (progress > lastProgress) {
                            lastProgress = progress;
                            context.progress(progress, "已导出 " + (written / (1024 * 1024)) + " MB");
                        }
                    }
                }
            } catch (Exception ex) {
                Files.deleteIfExists(output);
                throw ex;
            }
            context.setResult("export-" + task.getId() + ".tar");
            context.progress(100, "导出完成");
        });
        return task;
    }

    public SysTask buildImage(MultipartFile context, String tag, String dockerfile) throws IOException {
        if (context == null || context.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择构建上下文 tar 文件");
        }
        if (tag == null || tag.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写镜像名称和 Tag");
        }
        SysTask task = taskService.create("IMAGE_BUILD", "构建镜像: " + tag, tag);
        auditService.record("image", "build", tag, "taskId=" + task.getId(), "ACCEPTED", null, 0);
        Path tar = tempDir.resolve("build-" + task.getId() + ".tar");
        context.transferTo(tar);
        taskService.runAsync(task.getId(), ctx -> {
            StringBuilder output = new StringBuilder();
            AtomicReference<String> error = new AtomicReference<>();
            try (InputStream in = Files.newInputStream(tar)) {
                BuildImageCmd command = clientFactory.getClient().buildImageCmd(in)
                        .withTags(Set.of(tag))
                        .withPull(false);
                if (dockerfile != null && !dockerfile.isBlank()) {
                    command.withDockerfilePath(dockerfile);
                }
                command.exec(new ResultCallback.Adapter<BuildResponseItem>() {
                    @Override
                    public void onNext(BuildResponseItem item) {
                        if (item.getStream() != null) {
                            output.append(item.getStream());
                            ctx.progress(Math.min(90, 10 + output.length() / 500));
                        }
                        if (item.getError() != null) {
                            error.set(item.getError());
                        }
                    }
                }).awaitCompletion();
            } finally {
                Files.deleteIfExists(tar);
            }
            if (error.get() != null) {
                throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, error.get());
            }
            ctx.progress(100, "构建完成");
        });
        return task;
    }

    public ResponseEntity<Resource> download(Long taskId) throws IOException {
        SysTask task = taskService.get(taskId);
        if (!"IMAGE_EXPORT".equals(task.getTaskType())
                || !"SUCCESS".equals(task.getStatus())
                || isBlank(task.getResult())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "导出任务尚未完成");
        }
        Path file = exportsDir.resolve(task.getResult()).normalize();
        if (!file.startsWith(exportsDir) || !Files.exists(file)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "导出文件不存在或已被清理");
        }
        long size = Files.size(file);
        InputStreamResource resource = new InputStreamResource(
                new DeleteOnCloseInputStream(Files.newInputStream(file), file));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + task.getResult() + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(size)
                .body(resource);
    }

    private long estimateSize(List<String> refs) {
        try {
            List<Image> images = clientFactory.getClient().listImagesCmd().exec();
            long total = 0;
            for (Image image : images) {
                if (image.getRepoTags() == null) {
                    continue;
                }
                List<String> tags = Arrays.asList(image.getRepoTags());
                for (String ref : refs) {
                    if (tags.contains(ref)) {
                        total += image.getSize() == null ? 0 : image.getSize();
                        break;
                    }
                }
            }
            return total;
        } catch (Exception ex) {
            return 0;
        }
    }

    private String[] splitRef(String ref) {
        String value = ref.trim();
        int slash = value.lastIndexOf('/');
        int colon = value.lastIndexOf(':');
        if (colon > slash) {
            return new String[]{value.substring(0, colon), value.substring(colon + 1)};
        }
        return new String[]{value, "latest"};
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private <T> T run(ThrowingSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (NotFoundException ex) {
            throw new BusinessException(ErrorCode.NOT_FOUND, ex.getMessage());
        } catch (DockerException ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        }
    }

    private void runVoid(ThrowingRunnable action) {
        try {
            action.run();
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        }
    }

    private static class DeleteOnCloseInputStream extends FilterInputStream {

        private final Path path;

        private DeleteOnCloseInputStream(InputStream in, Path path) {
            super(in);
            this.path = path;
        }

        @Override
        public void close() throws IOException {
            try {
                super.close();
            } finally {
                Files.deleteIfExists(path);
            }
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
