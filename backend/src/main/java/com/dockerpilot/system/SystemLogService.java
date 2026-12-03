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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class SystemLogService {

    private final Path logFile;

    public SystemLogService(@Value("${logging.file.name:./logs/docker-pilot.log}") String logPath) {
        this.logFile = Path.of(logPath).toAbsolutePath().normalize();
    }

    public String tail(int lines, String keyword) throws Exception {
        if (!Files.exists(logFile)) {
            return "";
        }
        int safeLines = Math.min(Math.max(lines, 1), 5000);
        List<String> all = Files.readAllLines(logFile, StandardCharsets.UTF_8);
        List<String> filtered = keyword == null || keyword.isBlank() ? all
                : all.stream().filter(line -> line.contains(keyword)).toList();
        int from = Math.max(0, filtered.size() - safeLines);
        return String.join("\n", filtered.subList(from, filtered.size()));
    }

    public ResponseEntity<Resource> download() {
        if (!Files.exists(logFile)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "系统日志文件不存在");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"docker-pilot.log\"")
                .contentType(MediaType.TEXT_PLAIN)
                .body(new FileSystemResource(logFile));
    }
}
