package com.dockerpilot.system;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.task.entity.SysTask;
import com.dockerpilot.task.mapper.SysTaskMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.sql.DataSource;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SystemHealthServiceTest {

    @TempDir
    Path dataDir;

    @Test
    void checkReturnsResultsWhenTaskLookupFails() throws Exception {
        DockerClientFactory clientFactory = mock(DockerClientFactory.class);
        DataSource dataSource = mock(DataSource.class);
        SysTaskMapper taskMapper = mock(SysTaskMapper.class);

        when(dataSource.getConnection()).thenThrow(new IllegalStateException("database unavailable"));
        when(taskMapper.selectCount(any(Wrapper.class))).thenThrow(new IllegalStateException("lookup failed"));

        SystemHealthService service = new SystemHealthService(
                clientFactory,
                dataSource,
                taskMapper,
                dataDir.toString(),
                "12345678901234567890123456789012"
        );

        List<SystemHealthService.HealthCheck> checks = service.check();

        assertThat(checks).hasSize(7);
        assertThat(checks)
                .filteredOn(check -> "任务队列".equals(check.name()))
                .singleElement()
                .satisfies(check -> {
                    assertThat(check.status()).isEqualTo("DOWN");
                    assertThat(check.message()).isEqualTo("任务状态暂不可用");
                });
    }

    @Test
    void checkReportsBacklogWarnings() throws Exception {
        DockerClientFactory clientFactory = mock(DockerClientFactory.class);
        DataSource dataSource = mock(DataSource.class);
        SysTaskMapper taskMapper = mock(SysTaskMapper.class);

        when(dataSource.getConnection()).thenThrow(new IllegalStateException("database unavailable"));
        when(taskMapper.selectCount(any(Wrapper.class))).thenReturn(21L);

        SystemHealthService service = new SystemHealthService(
                clientFactory,
                dataSource,
                taskMapper,
                dataDir.toString(),
                "12345678901234567890123456789012"
        );

        SystemHealthService.HealthCheck taskCheck = service.check().stream()
                .filter(check -> "任务队列".equals(check.name()))
                .findFirst()
                .orElseThrow();

        assertThat(taskCheck.status()).isEqualTo("WARN");
        assertThat(taskCheck.message()).contains("21");
    }
}
