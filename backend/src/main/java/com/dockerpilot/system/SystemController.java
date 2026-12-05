package com.dockerpilot.system;

import com.dockerpilot.common.ApiResponse;
import com.dockerpilot.system.SystemBackupService.BackupInfo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/system")
public class SystemController {

    private final SystemConfigService configService;
    private final SystemBackupService backupService;
    private final SystemHealthService healthService;
    private final RegistryMirrorService registryMirrorService;
    private final String appVersion;
    private final String dataDir;
    private final String dockerHost;

    public SystemController(SystemConfigService configService,
                            SystemBackupService backupService,
                            SystemHealthService healthService,
                            RegistryMirrorService registryMirrorService,
                            @Value("${dockerpilot.version:0.1.0}") String appVersion,
                            @Value("${dockerpilot.data-dir}") String dataDir,
                            @Value("${dockerpilot.docker.host}") String dockerHost) {
        this.configService = configService;
        this.backupService = backupService;
        this.healthService = healthService;
        this.registryMirrorService = registryMirrorService;
        this.appVersion = appVersion;
        this.dataDir = dataDir;
        this.dockerHost = dockerHost;
    }

    @GetMapping("/info")
    public ApiResponse<SystemInfo> info() {
        return ApiResponse.ok(new SystemInfo(appVersion,
                System.getProperty("java.version"),
                System.getProperty("os.name") + " " + System.getProperty("os.version"),
                System.getProperty("os.arch"),
                dataDir,
                dockerHost,
                LocalDateTime.now().toString()));
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, String>> config() {
        return ApiResponse.ok(configService.getAll());
    }

    @PutMapping("/config")
    public ApiResponse<Void> updateConfig(@RequestBody Map<String, String> values) {
        configService.update(values);
        return ApiResponse.ok(null);
    }

    @GetMapping("/health")
    public ApiResponse<List<SystemHealthService.HealthCheck>> health() {
        return ApiResponse.ok(healthService.check());
    }

    @GetMapping("/registry-mirrors")
    public ApiResponse<RegistryMirrorService.MirrorState> registryMirrors() {
        return ApiResponse.ok(registryMirrorService.read());
    }

    @PostMapping("/backup")
    public ApiResponse<BackupInfo> backup() throws Exception {
        return ApiResponse.ok(backupService.create());
    }

    @GetMapping("/backups")
    public ApiResponse<List<BackupInfo>> backups() throws Exception {
        return ApiResponse.ok(backupService.list());
    }

    @GetMapping("/backups/{filename}/download")
    public ResponseEntity<Resource> download(@PathVariable String filename) {
        return backupService.download(filename);
    }

    @PostMapping(value = "/restore", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> restore(@RequestParam("file") MultipartFile file) throws Exception {
        return ApiResponse.ok(backupService.restore(file));
    }

    public record SystemInfo(String version, String javaVersion, String os, String arch,
                             String dataDir, String dockerHost, String serverTime) {
    }
}
