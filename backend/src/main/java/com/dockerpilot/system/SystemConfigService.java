package com.dockerpilot.system;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.system.entity.SysConfig;
import com.dockerpilot.system.mapper.SysConfigMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class SystemConfigService {

    private static final Logger log = LoggerFactory.getLogger(SystemConfigService.class);

    private static final Map<String, String> DEFAULTS = Map.of(
            "monitor.sample-interval-ms", "10000",
            "monitor.retention-days", "7",
            "logging.level", "INFO"
    );

    private final SysConfigMapper configMapper;

    public SystemConfigService(SysConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    public Map<String, String> getAll() {
        Map<String, String> result = new LinkedHashMap<>(DEFAULTS);
        for (SysConfig config : configMapper.selectList(null)) {
            result.put(config.getConfigKey(), config.getConfigValue());
        }
        return result;
    }

    public void update(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置不能为空");
        }
        for (Map.Entry<String, String> entry : values.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            validate(key, value);
            SysConfig existing = configMapper.selectOne(
                    new LambdaQueryWrapper<SysConfig>().eq(SysConfig::getConfigKey, key));
            if (existing == null) {
                existing = new SysConfig();
                existing.setConfigKey(key);
                existing.setConfigValue(value);
                existing.setUpdatedAt(LocalDateTime.now().toString());
                configMapper.insert(existing);
            } else {
                existing.setConfigValue(value);
                existing.setUpdatedAt(LocalDateTime.now().toString());
                configMapper.updateById(existing);
            }
            if ("logging.level".equals(key)) {
                try {
                    LoggingSystem.get(Thread.currentThread().getContextClassLoader())
                            .setLogLevel("com.dockerpilot", LogLevel.valueOf(value));
                } catch (Exception ex) {
                    log.warn("Failed to apply log level dynamically: {}", ex.getMessage());
                }
            }
        }
    }

    public long getLong(String key, long defaultValue) {
        try {
            return Long.parseLong(getAll().getOrDefault(key, String.valueOf(defaultValue)));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private void validate(String key, String value) {
        if (!DEFAULTS.containsKey(key)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的配置项: " + key);
        }
        try {
            switch (key) {
                case "monitor.sample-interval-ms" -> {
                    long interval = Long.parseLong(value);
                    if (interval < 3000 || interval > 300000) {
                        throw new BusinessException(ErrorCode.BAD_REQUEST, "采样间隔需在 3-300 秒之间");
                    }
                }
                case "monitor.retention-days" -> {
                    int days = Integer.parseInt(value);
                    if (days < 1 || days > 365) {
                        throw new BusinessException(ErrorCode.BAD_REQUEST, "保留天数需在 1-365 之间");
                    }
                }
                case "logging.level" -> LogLevel.valueOf(value);
                default -> {
                }
            }
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "配置值不合法: " + key);
        }
    }
}
