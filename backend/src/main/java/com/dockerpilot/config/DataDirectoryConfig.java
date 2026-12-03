package com.dockerpilot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Configuration
public class DataDirectoryConfig {

    @Bean
    public static BeanFactoryPostProcessor dataDirectoryCreator(
            @Value("${dockerpilot.data-dir}") String dataDir) {
        return beanFactory -> {
            try {
                Path base = Path.of(dataDir);
                Files.createDirectories(base);
                for (String sub : List.of("compose", "uploads", "exports", "backups", "temp")) {
                    Files.createDirectories(base.resolve(sub));
                }
            } catch (IOException e) {
                throw new UncheckedIOException("无法创建数据目录: " + dataDir, e);
            }
        };
    }
}
