package com.dockerpilot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

@Configuration
public class RestoreBootstrapConfig {

    @Bean
    public static BeanFactoryPostProcessor restoreApplier(@Value("${dockerpilot.data-dir}") String dataDir) {
        return beanFactory -> {
            Path base = Path.of(dataDir).toAbsolutePath().normalize();
            Path marker = base.resolve("restore.pending");
            if (!Files.exists(marker)) {
                return;
            }
            Path pending = base.resolve("restore-pending");
            try {
                Path pendingDb = pending.resolve("docker-pilot.db");
                if (Files.exists(pendingDb)) {
                    Files.copy(pendingDb, base.resolve("docker-pilot.db"), StandardCopyOption.REPLACE_EXISTING);
                    Files.deleteIfExists(base.resolve("docker-pilot.db-wal"));
                    Files.deleteIfExists(base.resolve("docker-pilot.db-shm"));
                }
                Path pendingCompose = pending.resolve("compose");
                if (Files.exists(pendingCompose)) {
                    Path compose = base.resolve("compose");
                    if (Files.exists(compose)) {
                        Files.move(compose, base.resolve("compose.bak-" + System.currentTimeMillis()));
                    }
                    Files.move(pendingCompose, compose);
                }
                Files.deleteIfExists(marker);
                deleteDirectory(pending);
            } catch (IOException ex) {
                throw new UncheckedIOException("应用备份恢复失败", ex);
            }
        };
    }

    private static void deleteDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        try (var stream = Files.walk(dir)) {
            for (Path path : stream.sorted(java.util.Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }
}
