package com.dockerpilot.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.task.entity.SysTask;
import com.dockerpilot.task.mapper.SysTaskMapper;
import com.github.dockerjava.api.model.Version;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

@Service
public class SystemHealthService {

    private final DockerClientFactory clientFactory;
    private final DataSource dataSource;
    private final SysTaskMapper taskMapper;
    private final Path dataDir;
    private final String jwtSecret;
    private final ExecutorService healthExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public SystemHealthService(DockerClientFactory clientFactory,
                               DataSource dataSource,
                               SysTaskMapper taskMapper,
                               @Value("${dockerpilot.data-dir}") String dataDir,
                               @Value("${dockerpilot.jwt.secret}") String jwtSecret) {
        this.clientFactory = clientFactory;
        this.dataSource = dataSource;
        this.taskMapper = taskMapper;
        this.dataDir = Path.of(dataDir).toAbsolutePath().normalize();
        this.jwtSecret = jwtSecret;
    }

    public List<HealthCheck> check() {
        List<Future<HealthCheck>> futures = List.of(
                healthExecutor.submit(this::dockerCheck),
                healthExecutor.submit(this::composeCheck),
                healthExecutor.submit(this::databaseCheck),
                healthExecutor.submit(this::diskCheck),
                healthExecutor.submit(this::dataDirCheck),
                healthExecutor.submit(this::taskCheck),
                healthExecutor.submit(this::jwtCheck)
        );
        List<HealthCheck> checks = new ArrayList<>(futures.size());
        for (int i = 0; i < futures.size(); i++) {
            checks.add(awaitCheck(futures.get(i), checkName(i)));
        }
        return checks;
    }

    @PreDestroy
    void shutdown() {
        healthExecutor.shutdownNow();
    }

    private HealthCheck awaitCheck(Future<HealthCheck> future, String name) {
        try {
            return future.get(4, TimeUnit.SECONDS);
        } catch (TimeoutException ex) {
            future.cancel(true);
            return new HealthCheck(name, "DOWN", "检查超时");
        } catch (Exception ex) {
            return new HealthCheck(name, "DOWN", "检查暂不可用");
        }
    }

    private String checkName(int index) {
        return switch (index) {
            case 0 -> "Docker Engine";
            case 1 -> "Docker Compose";
            case 2 -> "SQLite";
            case 3 -> "磁盘空间";
            case 4 -> "数据目录";
            case 5 -> "任务队列";
            default -> "JWT 密钥";
        };
    }

    private HealthCheck dockerCheck() {
        try {
            clientFactory.getClient().pingCmd().exec();
            Version version = clientFactory.getClient().versionCmd().exec();
            return new HealthCheck("Docker Engine", "UP", "版本 " + version.getVersion());
        } catch (Exception ex) {
            return new HealthCheck("Docker Engine", "DOWN", ex.getMessage());
        }
    }

    private HealthCheck composeCheck() {
        try {
            Process process = new ProcessBuilder("docker", "compose", "version", "--short")
                    .redirectErrorStream(true).start();
            if (!process.waitFor(3, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return new HealthCheck("Docker Compose", "DOWN", "命令执行超时");
            }
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return new HealthCheck("Docker Compose", process.exitValue() == 0 ? "UP" : "DOWN", output);
        } catch (Exception ex) {
            return new HealthCheck("Docker Compose", "DOWN", ex.getMessage());
        }
    }

    private HealthCheck databaseCheck() {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("PRAGMA integrity_check")) {
            String result = resultSet.next() ? resultSet.getString(1) : "unknown";
            return new HealthCheck("SQLite", "ok".equalsIgnoreCase(result) ? "UP" : "DOWN", result);
        } catch (Exception ex) {
            return new HealthCheck("SQLite", "DOWN", ex.getMessage());
        }
    }

    private HealthCheck diskCheck() {
        try {
            FileStore store = Files.getFileStore(dataDir);
            long total = store.getTotalSpace();
            long usable = store.getUsableSpace();
            double freeRatio = total == 0 ? 0 : (double) usable / total;
            String message = String.format("可用 %.1f GB / 总计 %.1f GB",
                    usable / 1024.0 / 1024 / 1024, total / 1024.0 / 1024 / 1024);
            return new HealthCheck("磁盘空间", freeRatio < 0.1 ? "WARN" : "UP", message);
        } catch (Exception ex) {
            return new HealthCheck("磁盘空间", "DOWN", ex.getMessage());
        }
    }

    private HealthCheck dataDirCheck() {
        try {
            Files.createDirectories(dataDir);
            Path temp = Files.createTempFile(dataDir, ".health-", ".tmp");
            Files.deleteIfExists(temp);
            return new HealthCheck("数据目录", "UP", dataDir.toString());
        } catch (Exception ex) {
            return new HealthCheck("数据目录", "DOWN", ex.getMessage());
        }
    }

    private HealthCheck taskCheck() {
        try {
            long backlog = taskMapper.selectCount(new LambdaQueryWrapper<SysTask>()
                    .in(SysTask::getStatus, List.of("PENDING", "RUNNING")));
            return new HealthCheck("任务队列", backlog > 20 ? "WARN" : "UP",
                    "待处理/执行中任务：" + backlog);
        } catch (Exception ex) {
            return new HealthCheck("任务队列", "DOWN", "任务状态暂不可用");
        }
    }

    private HealthCheck jwtCheck() {
        return new HealthCheck("JWT 密钥", jwtSecret != null && jwtSecret.length() >= 32 ? "UP" : "WARN",
                jwtSecret != null && jwtSecret.length() >= 32 ? "长度符合要求" : "密钥长度不足 32 字符");
    }

    public record HealthCheck(String name, String status, String message) {
    }
}
