package com.dockerpilot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

@Component
public class StorageCleanup {

    private static final Logger log = LoggerFactory.getLogger(StorageCleanup.class);

    private final Path exportsDir;
    private final Path tempDir;

    public StorageCleanup(@Value("${dockerpilot.data-dir}") String dataDir) {
        Path base = Path.of(dataDir).toAbsolutePath().normalize();
        this.exportsDir = base.resolve("exports");
        this.tempDir = base.resolve("temp");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void cleanupOnStartup() {
        int removed = cleanDir(exportsDir, 24L * 60 * 60 * 1000)
                + cleanDir(tempDir, 60L * 60 * 1000);
        if (removed > 0) {
            log.info("Cleaned up {} stale export/temp file(s)", removed);
        }
    }

    private int cleanDir(Path dir, long maxAgeMillis) {
        if (!Files.isDirectory(dir)) {
            return 0;
        }
        long cutoff = System.currentTimeMillis() - maxAgeMillis;
        int removed = 0;
        try (Stream<Path> stream = Files.list(dir)) {
            for (Path file : stream.toList()) {
                if (!Files.isRegularFile(file)) {
                    continue;
                }
                try {
                    if (Files.getLastModifiedTime(file).toMillis() < cutoff) {
                        Files.deleteIfExists(file);
                        removed++;
                    }
                } catch (IOException ignored) {
                    // 跳过无法清理的文件
                }
            }
        } catch (IOException ignored) {
            // 目录不可读时跳过
        }
        return removed;
    }
}
