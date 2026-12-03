package com.dockerpilot.docker.compose;

import com.dockerpilot.audit.AuditService;
import com.dockerpilot.docker.DockerClientFactory;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.docker.compose.dto.ComposeProjectDetail;
import com.dockerpilot.docker.compose.dto.ComposeProjectRequest;
import com.dockerpilot.docker.compose.dto.ComposeValidateResult;
import com.dockerpilot.docker.compose.dto.ComposeVersionSummary;
import com.dockerpilot.docker.compose.entity.ComposeProject;
import com.dockerpilot.docker.compose.entity.ComposeVersion;
import com.dockerpilot.docker.compose.mapper.ComposeProjectMapper;
import com.dockerpilot.docker.compose.mapper.ComposeVersionMapper;
import com.dockerpilot.docker.container.ContainerListItem;
import com.dockerpilot.docker.container.ContainerService;
import com.dockerpilot.security.SelfContainerGuard;
import com.dockerpilot.task.TaskService;
import com.dockerpilot.task.entity.SysTask;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

@Service
public class ComposeService {

    private static final int MAX_OUTPUT = 200_000;

    private final ComposeProjectMapper projectMapper;
    private final ComposeVersionMapper versionMapper;
    private final TaskService taskService;
    private final ContainerService containerService;
    private final DockerClientFactory clientFactory;
    private final AuditService auditService;
    private final SelfContainerGuard selfGuard;
    private final Path composeRoot;

    public ComposeService(ComposeProjectMapper projectMapper,
                          ComposeVersionMapper versionMapper,
                          TaskService taskService,
                          ContainerService containerService,
                          DockerClientFactory clientFactory,
                          AuditService auditService,
                          SelfContainerGuard selfGuard,
                          @Value("${dockerpilot.data-dir}") String dataDir) {
        this.projectMapper = projectMapper;
        this.versionMapper = versionMapper;
        this.taskService = taskService;
        this.containerService = containerService;
        this.clientFactory = clientFactory;
        this.auditService = auditService;
        this.selfGuard = selfGuard;
        this.composeRoot = Path.of(dataDir, "compose").toAbsolutePath().normalize();
    }

    public PageResult<ComposeProject> list(String search, int page, int pageSize) {
        LambdaQueryWrapper<ComposeProject> wrapper = new LambdaQueryWrapper<>();
        if (search != null && !search.isBlank()) {
            wrapper.like(ComposeProject::getProjectName, search)
                    .or()
                    .like(ComposeProject::getDescription, search);
        }
        wrapper.orderByDesc(ComposeProject::getUpdatedAt);
        List<ComposeProject> all = projectMapper.selectList(wrapper);
        int total = all.size();
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 100);
        int from = Math.min((safePage - 1) * safePageSize, total);
        int to = Math.min(from + safePageSize, total);
        return new PageResult<>(all.subList(from, to), total, safePage, safePageSize);
    }

    public ComposeProjectDetail detail(Long id) {
        ComposeProject project = getProject(id);
        ComposeProjectDetail detail = new ComposeProjectDetail();
        detail.setProject(project);
        detail.setYaml(readComposeFile(project));
        detail.setEnv(readEnvFile(project));
        detail.setVersions(listVersions(id));
        return detail;
    }

    public ComposeProject create(ComposeProjectRequest request) {
        String target = request.getName() == null ? "" : request.getName().trim().toLowerCase();
        return auditService.audit("compose", "create", target, "name=" + request.getName(), () -> doCreate(request));
    }

    private ComposeProject doCreate(ComposeProjectRequest request) {
        String name = normalizeName(request.getName());
        Long exists = projectMapper.selectCount(
                new LambdaQueryWrapper<ComposeProject>().eq(ComposeProject::getProjectName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "项目名称已存在");
        }
        Path projectDir = safeProjectDir(name);
        try {
            if (Files.exists(projectDir) && isEmptyDirectory(projectDir) == false) {
                throw new BusinessException(ErrorCode.CONFLICT, "项目目录已存在且不为空: " + projectDir);
            }
            Files.createDirectories(projectDir);
            Path composeFile = projectDir.resolve("compose.yaml");
            writeString(composeFile, request.getYaml());
            String envPath = null;
            if (request.getEnv() != null && !request.getEnv().isBlank()) {
                Path envFile = projectDir.resolve(".env");
                writeString(envFile, request.getEnv());
                envPath = envFile.toString();
            }
            String now = now();
            ComposeProject project = new ComposeProject();
            project.setProjectName(name);
            project.setDescription(request.getDescription());
            project.setProjectDir(projectDir.toString());
            project.setComposeFilePath(composeFile.toString());
            project.setEnvFilePath(envPath);
            project.setSource(request.getSource() == null || request.getSource().isBlank()
                    ? "CREATED" : request.getSource());
            project.setServiceCount(countServices(request.getYaml()));
            project.setCreatedAt(now);
            project.setUpdatedAt(now);
            projectMapper.insert(project);
            insertVersion(project.getId(), request.getYaml(), "初始版本");
            return project;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "创建项目文件失败: " + ex.getMessage());
        }
    }

    public ComposeProject update(Long id, ComposeProjectRequest request) {
        return auditService.audit("compose", "update", "id=" + id,
                "name=" + request.getName(), () -> doUpdate(id, request));
    }

    private ComposeProject doUpdate(Long id, ComposeProjectRequest request) {
        ComposeProject project = getProject(id);
        try {
            Path composeFile = safeComposeFile(project);
            writeString(composeFile, request.getYaml());
            project.setServiceCount(countServices(request.getYaml()));
            if (request.getDescription() != null) {
                project.setDescription(request.getDescription());
            }
            if (request.getEnv() != null) {
                Path projectDir = safeProjectDir(project.getProjectName());
                Path envFile = projectDir.resolve(".env");
                if (request.getEnv().isBlank()) {
                    Files.deleteIfExists(envFile);
                    project.setEnvFilePath(null);
                } else {
                    writeString(envFile, request.getEnv());
                    project.setEnvFilePath(envFile.toString());
                }
            }
            project.setUpdatedAt(now());
            projectMapper.updateById(project);
            insertVersion(project.getId(), request.getYaml(), "保存修改");
            return project;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "保存项目文件失败: " + ex.getMessage());
        }
    }

    public ComposeValidateResult validate(Long id) {
        ComposeProject project = getProject(id);
        ProcessResult result = runCompose(project, List.of("config"), 30);
        return new ComposeValidateResult(result.exitCode == 0, result.exitCode, truncate(result.output));
    }

    public SysTask up(Long id) {
        ComposeProject project = getProject(id);
        return auditService.audit("compose", "up", project.getProjectName(), "id=" + id, () -> {
            selfGuard.assertNotSelfCompose(project.getProjectName());
            SysTask task = taskService.create("COMPOSE_UP", "部署项目: " + project.getProjectName(), "{}");
            taskService.runAsync(task.getId(), context -> {
                context.progress(10, "开始执行 compose up");
                ProcessResult result = runCompose(project, List.of("up", "-d"), 300);
                if (result.exitCode != 0) {
                    throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
                }
                context.progress(90, truncate(result.output));
                project.setLastDeployedAt(now());
                project.setUpdatedAt(now());
                projectMapper.updateById(project);
            });
            return task;
        });
    }

    public void stop(Long id) {
        ComposeProject project = getProject(id);
        auditService.auditVoid("compose", "stop", project.getProjectName(), "id=" + id, () -> {
            selfGuard.assertNotSelfCompose(project.getProjectName());
            ProcessResult result = runCompose(project, List.of("stop"), 120);
            if (result.exitCode != 0) {
                throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
            }
        });
    }

    public void restart(Long id) {
        ComposeProject project = getProject(id);
        auditService.auditVoid("compose", "restart", project.getProjectName(), "id=" + id, () -> {
            selfGuard.assertNotSelfCompose(project.getProjectName());
            ProcessResult result = runCompose(project, List.of("restart"), 180);
            if (result.exitCode != 0) {
                throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
            }
        });
    }

    public SysTask down(Long id, boolean removeVolumes) {
        ComposeProject project = getProject(id);
        return auditService.audit("compose", "down", project.getProjectName(),
                "id=" + id + ",removeVolumes=" + removeVolumes, () -> {
            selfGuard.assertNotSelfCompose(project.getProjectName());
            SysTask task = taskService.create("COMPOSE_DOWN", "停止并删除项目: " + project.getProjectName(), "{}");
            taskService.runAsync(task.getId(), context -> {
                List<String> args = new ArrayList<>(List.of("down", "--remove-orphans"));
                if (removeVolumes) {
                    args.add("-v");
                }
                context.progress(10, "开始执行 compose down");
                ProcessResult result = runCompose(project, args, 180);
                if (result.exitCode != 0) {
                    throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
                }
                context.progress(90, truncate(result.output));
            });
            return task;
        });
    }

    public void delete(Long id, boolean removeVolumes, boolean deleteFiles) {
        ComposeProject project = getProject(id);
        auditService.auditVoid("compose", "delete", project.getProjectName(),
                "removeVolumes=" + removeVolumes + ",deleteFiles=" + deleteFiles, () -> {
            selfGuard.assertNotSelfCompose(project.getProjectName());
            List<String> args = new ArrayList<>(List.of("down", "--remove-orphans"));
            if (removeVolumes) {
                args.add("-v");
            }
            ProcessResult result = runCompose(project, args, 180);
            if (result.exitCode != 0) {
                throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
            }
            if (deleteFiles) {
                Path projectDir = Path.of(project.getProjectDir()).toAbsolutePath().normalize();
                ensureWithin(projectDir);
                if (!projectDir.equals(composeRoot)) {
                    try {
                        deleteDirectory(projectDir);
                    } catch (IOException ex) {
                        throw new BusinessException(ErrorCode.INTERNAL_ERROR,
                                "删除项目文件失败: " + ex.getMessage());
                    }
                }
            }
            versionMapper.delete(new LambdaQueryWrapper<ComposeVersion>()
                    .eq(ComposeVersion::getProjectId, id));
            projectMapper.deleteById(id);
        });
    }

    public String logs(Long id, int tail) {
        ComposeProject project = getProject(id);
        int safeTail = Math.min(Math.max(tail, 1), 2000);
        ProcessResult result = runCompose(project,
                List.of("logs", "--no-color", "--tail", String.valueOf(safeTail)), 60);
        if (result.exitCode != 0) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, truncate(result.output));
        }
        return truncate(result.output);
    }

    public List<ContainerListItem> containers(Long id) {
        ComposeProject project = getProject(id);
        return containerService.listByComposeProject(project.getProjectName());
    }

    public List<ComposeVersionSummary> listVersions(Long id) {
        List<ComposeVersion> versions = versionMapper.selectList(
                new LambdaQueryWrapper<ComposeVersion>()
                        .eq(ComposeVersion::getProjectId, id)
                        .orderByDesc(ComposeVersion::getVersionNo));
        List<ComposeVersionSummary> summaries = new ArrayList<>();
        for (ComposeVersion version : versions) {
            ComposeVersionSummary summary = new ComposeVersionSummary();
            summary.setId(version.getId());
            summary.setVersionNo(version.getVersionNo());
            summary.setChangeNote(version.getChangeNote());
            summary.setCreatedAt(version.getCreatedAt());
            summaries.add(summary);
        }
        return summaries;
    }

    public List<ExternalProject> externalProjects() {
        var known = projectMapper.selectList(null).stream()
                .map(ComposeProject::getProjectName).collect(java.util.stream.Collectors.toSet());
        Map<String, ExternalProject> result = new java.util.LinkedHashMap<>();
        for (com.github.dockerjava.api.model.Container container
                : clientFactory.getClient().listContainersCmd().withShowAll(true).exec()) {
            if (container.getLabels() == null) {
                continue;
            }
            String name = container.getLabels().get("com.docker.compose.project");
            if (name == null || known.contains(name)) {
                continue;
            }
            String dir = container.getLabels().get("com.docker.compose.project.working_dir");
            ExternalProject existing = result.get(name);
            result.put(name, new ExternalProject(name,
                    dir != null ? dir : (existing == null ? null : existing.workingDir()),
                    (existing == null ? 0 : existing.containerCount()) + 1));
        }
        return new java.util.ArrayList<>(result.values());
    }

    public ComposeProject importDirectory(String name, String directory) {
        String projectName = normalizeName(name);
        Long exists = projectMapper.selectCount(new LambdaQueryWrapper<ComposeProject>()
                .eq(ComposeProject::getProjectName, projectName));
        if (exists != null && exists > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "项目名称已存在");
        }
        Path dir = safeProjectDir(directory);
        Path composeFile = dir.resolve("compose.yaml");
        if (!Files.exists(composeFile)) {
            composeFile = dir.resolve("docker-compose.yml");
        }
        if (!Files.exists(composeFile)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "目录中未找到 compose.yaml 或 docker-compose.yml");
        }
        try {
            String yaml = Files.readString(composeFile, StandardCharsets.UTF_8);
            String now = now();
            ComposeProject project = new ComposeProject();
            project.setProjectName(projectName);
            project.setDescription("从目录导入");
            project.setProjectDir(dir.toString());
            project.setComposeFilePath(composeFile.toString());
            project.setSource("IMPORTED");
            project.setServiceCount(countServices(yaml));
            project.setCreatedAt(now);
            project.setUpdatedAt(now);
            projectMapper.insert(project);
            insertVersion(project.getId(), yaml, "从目录导入");
            return project;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "导入目录失败: " + ex.getMessage());
        }
    }

    public ComposeVersion getVersion(Long id, Integer versionNo) {
        ComposeVersion version = versionMapper.selectOne(
                new LambdaQueryWrapper<ComposeVersion>()
                        .eq(ComposeVersion::getProjectId, id)
                        .eq(ComposeVersion::getVersionNo, versionNo));
        if (version == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "版本不存在");
        }
        return version;
    }

    public ComposeProjectDetail restore(Long id, Integer versionNo) {
        ComposeVersion version = getVersion(id, versionNo);
        ComposeProject project = getProject(id);
        try {
            writeString(safeComposeFile(project), version.getYamlContent());
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "恢复版本失败: " + ex.getMessage());
        }
        project.setServiceCount(countServices(version.getYamlContent()));
        project.setUpdatedAt(now());
        projectMapper.updateById(project);
        insertVersion(id, version.getYamlContent(), "恢复自版本 " + versionNo);
        return detail(id);
    }

    private ComposeProject getProject(Long id) {
        ComposeProject project = projectMapper.selectById(id);
        if (project == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Compose 项目不存在");
        }
        return project;
    }

    private void insertVersion(Long projectId, String yaml, String note) {
        ComposeVersion latest = versionMapper.selectOne(
                new LambdaQueryWrapper<ComposeVersion>()
                        .eq(ComposeVersion::getProjectId, projectId)
                        .orderByDesc(ComposeVersion::getVersionNo)
                        .last("LIMIT 1"));
        int next = latest == null || latest.getVersionNo() == null ? 1 : latest.getVersionNo() + 1;
        ComposeVersion version = new ComposeVersion();
        version.setProjectId(projectId);
        version.setVersionNo(next);
        version.setYamlContent(yaml);
        version.setChangeNote(note);
        version.setCreatedAt(now());
        versionMapper.insert(version);
    }

    private String readComposeFile(ComposeProject project) {
        try {
            Path file = safeComposeFile(project);
            return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
        } catch (IOException ex) {
            return "";
        }
    }

    private String readEnvFile(ComposeProject project) {
        if (project.getEnvFilePath() == null) {
            return "";
        }
        try {
            Path file = Path.of(project.getEnvFilePath()).toAbsolutePath().normalize();
            ensureWithin(file);
            return Files.exists(file) ? Files.readString(file, StandardCharsets.UTF_8) : "";
        } catch (IOException ex) {
            return "";
        }
    }

    private Path safeComposeFile(ComposeProject project) {
        Path file = Path.of(project.getComposeFilePath()).toAbsolutePath().normalize();
        ensureWithin(file);
        return file;
    }

    private Path safeProjectDir(String name) {
        Path dir = composeRoot.resolve(name).normalize();
        ensureWithin(dir);
        return dir;
    }

    private void ensureWithin(Path path) {
        if (!path.startsWith(composeRoot)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "非法项目路径");
        }
    }

    private String normalizeName(String name) {
        String value = name == null ? "" : name.trim().toLowerCase();
        if (!value.matches("[a-z0-9][a-z0-9_-]{0,62}")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "项目名称只能包含小写字母、数字、下划线和短横线，且以字母或数字开头");
        }
        return value;
    }

    private int countServices(String yaml) {
        try {
            Object loaded = new Yaml(new SafeConstructor(new LoaderOptions())).load(yaml);
            if (loaded instanceof Map<?, ?> map) {
                Object services = map.get("services");
                if (services instanceof Map<?, ?> serviceMap) {
                    return serviceMap.size();
                }
            }
        } catch (Exception ignored) {
            // YAML 语法错误时服务数量记为 0，由 compose config 校验给出错误
        }
        return 0;
    }

    private void writeString(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private boolean isEmptyDirectory(Path dir) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.findAny().isEmpty();
        }
    }

    private void deleteDirectory(Path dir) throws IOException {
        try (Stream<Path> stream = Files.walk(dir)) {
            for (Path path : stream.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private ProcessResult runCompose(ComposeProject project, List<String> args, long timeoutSeconds) {
        List<String> command = new ArrayList<>();
        command.add("docker");
        command.add("compose");
        command.add("--project-name");
        command.add(project.getProjectName());
        command.add("--file");
        command.add(project.getComposeFilePath());
        if (project.getEnvFilePath() != null && !project.getEnvFilePath().isBlank()) {
            command.add("--env-file");
            command.add(project.getEnvFilePath());
        }
        command.addAll(args);
        Path workDir = Path.of(project.getProjectDir()).toAbsolutePath().normalize();
        ensureWithin(workDir);
        return run(workDir, command, timeoutSeconds);
    }

    private ProcessResult run(Path workDir, List<String> command, long timeoutSeconds) {
        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(workDir.toFile());
        builder.redirectErrorStream(true);
        Process process;
        try {
            process = builder.start();
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE,
                    "无法启动 docker compose 命令: " + ex.getMessage());
        }
        StringBuilder output = new StringBuilder();
        Thread reader = new Thread(() -> {
            try (BufferedReader bufferedReader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = bufferedReader.readLine()) != null) {
                    synchronized (output) {
                        output.append(line).append('\n');
                        if (output.length() > MAX_OUTPUT) {
                            output.delete(0, output.length() - MAX_OUTPUT / 2);
                        }
                    }
                }
            } catch (IOException ignored) {
                // 进程结束时流关闭
            }
        });
        reader.setDaemon(true);
        reader.start();
        boolean finished;
        try {
            finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            process.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, "命令执行被中断");
        }
        if (!finished) {
            process.destroyForcibly();
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE,
                    "docker compose 命令执行超时（" + timeoutSeconds + " 秒）");
        }
        try {
            reader.join(2000);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        synchronized (output) {
            return new ProcessResult(process.exitValue(), output.toString());
        }
    }

    private String truncate(String output) {
        if (output == null) {
            return "";
        }
        return output.length() <= 8000 ? output : output.substring(output.length() - 8000);
    }

    private String now() {
        return LocalDateTime.now().toString();
    }

    private record ProcessResult(int exitCode, String output) {
    }

    public record ExternalProject(String name, String workingDir, int containerCount) {
    }
}
