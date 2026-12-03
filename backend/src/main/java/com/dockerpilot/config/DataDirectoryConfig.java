package com.dockerpilot.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class DataDirectoryConfig {

    @Bean
    public static BeanFactoryPostProcessor dataDirectoryCreator(
            @Value("${dockerpilot.data-dir}") String dataDir) {
        return beanFactory -> {
            try {
                Files.createDirectories(Path.of(dataDir));
            } catch (IOException e) {
                throw new UncheckedIOException("无法创建数据目录: " + dataDir, e);
            }
        };
    }
}
