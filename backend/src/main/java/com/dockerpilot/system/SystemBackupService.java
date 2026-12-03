package com.dockerpilot.system;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

@Service
public class SystemBackupService {

    private final DataSource dataSource;
    private final Path dataDir;
    private final Path backupsDir;
    private final Path composeDir;

    public SystemBackupService(DataSource dataSource,
                               @Value("${dockerpilot.data-dir}") String dataDir) {
        this.dataSource = dataSource;
        this.dataDir = Path.of(dataDir).toAbsolutePath().normalize();
        this.backupsDir = this.dataDir.resolve("backups");
        this.composeDir = this.dataDir.resolve("compose");
    }

    public BackupInfo create() throws Exception {
        Files.createDirectories(backupsDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path snapshot = backupsDir.resolve(".snapshot-" + stamp + ".db");
        Path backup = backupsDir.resolve("backup-" + stamp + ".zip");
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("VACUUM INTO '" + snapshot.toString().replace('\\', '/').replace("'", "''") + "'");
        }
        try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(backup))) {
            addFile(zip, snapshot, "docker-pilot.db");
            if (Files.isDirectory(composeDir)) {
                try (var stream = Files.walk(composeDir)) {
                    for (Path file : stream.filter(Files::isRegularFile).toList()) {
                        String entry = "compose/" + composeDir.relativize(file).toString().replace('\\', '/');
                        addFile(zip, file, entry);
                    }
                }
            }
        } finally {
            Files.deleteIfExists(snapshot);
        }
        return toInfo(backup);
    }

    public List<BackupInfo> list() throws IOException {
        if (!Files.isDirectory(backupsDir)) {
            return List.of();
        }
        try (var stream = Files.list(backupsDir)) {
            return stream.filter(p -> p.getFileName().toString().endsWith(".zip"))
                    .sorted((a, b) -> b.getFileName().toString().compareTo(a.getFileName().toString()))
                    .map(this::toInfo)
                    .toList();
        }
    }

    public ResponseEntity<Resource> download(String filename) {
        Path file = backupsDir.resolve(filename).normalize();
        if (!file.startsWith(backupsDir) || !Files.exists(file)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "备份文件不存在");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(new FileSystemResource(file));
    }

    public String restore(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择备份文件");
        }
        Path pending = dataDir.resolve("restore-pending");
        deleteDirectory(pending);
        Files.createDirectories(pending);
        try (InputStream in = file.getInputStream(); ZipInputStream zip = new ZipInputStream(in)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                Path target = pending.resolve(entry.getName()).normalize();
                if (!target.startsWith(pending)) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST, "备份文件包含非法路径");
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(zip, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
        if (!Files.exists(pending.resolve("docker-pilot.db"))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "备份文件中缺少数据库");
        }
        Files.writeString(dataDir.resolve("restore.pending"), "pending");
        return "恢复包已就绪，请重启 DockerPilot 使恢复生效";
    }

    private void addFile(ZipOutputStream zip, Path file, String entryName) throws IOException {
        zip.putNextEntry(new ZipEntry(entryName));
        Files.copy(file, zip);
        zip.closeEntry();
    }

    private BackupInfo toInfo(Path file) {
        try {
            return new BackupInfo(file.getFileName().toString(), Files.size(file),
                    Files.getLastModifiedTime(file).toInstant().toString());
        } catch (IOException ex) {
            return new BackupInfo(file.getFileName().toString(), 0, "");
        }
    }

    private void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            for (Path path : stream.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    public record BackupInfo(String name, long size, String createdAt) {
    }
}
