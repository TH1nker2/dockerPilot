package com.dockerpilot.monitor;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.monitor.mapper.ContainerMetricMapper;
import com.dockerpilot.monitor.mapper.HostMetricMapper;
import com.dockerpilot.system.SystemConfigService;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.model.BlkioStatEntry;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.StatisticNetworksConfig;
import com.github.dockerjava.api.model.Statistics;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class MonitorService {

    private static final Logger log = LoggerFactory.getLogger(MonitorService.class);

    private final DockerClientFactory clientFactory;
    private final HostMetricMapper hostMapper;
    private final ContainerMetricMapper containerMapper;
    private final SystemConfigService configService;
    private final Path dataDir;
    private final int retentionDays;

    public MonitorService(DockerClientFactory clientFactory,
                          HostMetricMapper hostMapper,
                          ContainerMetricMapper containerMapper,
                          SystemConfigService configService,
                          @Value("${dockerpilot.data-dir}") String dataDir,
                          @Value("${dockerpilot.monitor.retention-days:7}") int retentionDays) {
        this.clientFactory = clientFactory;
        this.hostMapper = hostMapper;
        this.containerMapper = containerMapper;
        this.configService = configService;
        this.dataDir = Path.of(dataDir).toAbsolutePath().normalize();
        this.retentionDays = retentionDays;
    }

    public HostView currentHost() {
        return collectHost();
    }

    public List<ContainerView> currentContainers() {
        try {
            List<Container> containers = clientFactory.getClient().listContainersCmd().exec();
            List<ContainerView> views = new ArrayList<>();
            for (Container container : containers) {
                Statistics statistics = stats(container.getId());
                if (statistics != null) {
                    views.add(toView(container, statistics));
                }
            }
            return views;
        } catch (Exception ex) {
            log.debug("Collect container stats failed: {}", ex.getMessage());
            return List.of();
        }
    }

    public List<HostMetric> hostHistory(int minutes) {
        String since = LocalDateTime.now().minusMinutes(Math.max(1, Math.min(minutes, 168 * 60))).toString();
        return hostMapper.selectList(new LambdaQueryWrapper<HostMetric>()
                .ge(HostMetric::getSampledAt, since)
                .orderByAsc(HostMetric::getSampledAt));
    }

    public List<ContainerMetric> containerHistory(String containerId, int minutes) {
        String since = LocalDateTime.now().minusMinutes(Math.max(1, Math.min(minutes, 168 * 60))).toString();
        return containerMapper.selectList(new LambdaQueryWrapper<ContainerMetric>()
                .eq(ContainerMetric::getContainerId, containerId)
                .ge(ContainerMetric::getSampledAt, since)
                .orderByAsc(ContainerMetric::getSampledAt));
    }

    private volatile long lastSample = 0;

    @Scheduled(fixedDelay = 1000)
    public void sampleTick() {
        long interval = configService.getLong("monitor.sample-interval-ms", 10000);
        if (System.currentTimeMillis() - lastSample < interval) {
            return;
        }
        lastSample = System.currentTimeMillis();
        sample();
    }

    public void sample() {
        try {
            HostView host = collectHost();
            HostMetric hostMetric = new HostMetric();
            hostMetric.setCpuPercent(host.cpuPercent());
            hostMetric.setMemTotal(host.memTotal());
            hostMetric.setMemUsed(host.memUsed());
            hostMetric.setDiskTotal(host.diskTotal());
            hostMetric.setDiskUsed(host.diskUsed());
            hostMetric.setSampledAt(LocalDateTime.now().toString());
            hostMapper.insert(hostMetric);
            for (ContainerView view : currentContainers()) {
                ContainerMetric metric = new ContainerMetric();
                metric.setContainerId(view.containerId());
                metric.setContainerName(view.containerName());
                metric.setCpuPercent(view.cpuPercent());
                metric.setMemUsage(view.memUsage());
                metric.setMemLimit(view.memLimit());
                metric.setNetRx(view.netRx());
                metric.setNetTx(view.netTx());
                metric.setBlockRead(view.blockRead());
                metric.setBlockWrite(view.blockWrite());
                metric.setPids(view.pids());
                metric.setSampledAt(LocalDateTime.now().toString());
                containerMapper.insert(metric);
            }
        } catch (Exception ex) {
            log.debug("Monitor sampling skipped: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelay = 60L * 60L * 1000L)
    public void cleanup() {
        int days = (int) configService.getLong("monitor.retention-days", retentionDays);
        String cutoff = LocalDateTime.now().minusDays(days).toString();
        hostMapper.delete(new LambdaQueryWrapper<HostMetric>().lt(HostMetric::getSampledAt, cutoff));
        containerMapper.delete(new LambdaQueryWrapper<ContainerMetric>().lt(ContainerMetric::getSampledAt, cutoff));
    }

    private Statistics stats(String containerId) {
        AtomicReference<Statistics> reference = new AtomicReference<>();
        try {
            clientFactory.getClient().statsCmd(containerId).withNoStream(true)
                    .exec(new ResultCallback.Adapter<Statistics>() {
                        @Override
                        public void onNext(Statistics statistics) {
                            reference.set(statistics);
                        }
                    }).awaitCompletion();
        } catch (Exception ex) {
            return null;
        }
        return reference.get();
    }

    private ContainerView toView(Container container, Statistics statistics) {
        String name = container.getNames() != null && container.getNames().length > 0
                ? container.getNames()[0].replaceFirst("^/", "") : container.getId();
        double cpu = 0;
        try {
            long cpuDelta = statistics.getCpuStats().getCpuUsage().getTotalUsage()
                    - statistics.getPreCpuStats().getCpuUsage().getTotalUsage();
            long systemDelta = statistics.getCpuStats().getSystemCpuUsage()
                    - statistics.getPreCpuStats().getSystemCpuUsage();
            long cpus = statistics.getCpuStats().getOnlineCpus() == null ? 1 : statistics.getCpuStats().getOnlineCpus();
            if (systemDelta > 0) {
                cpu = Math.round((double) cpuDelta / systemDelta * cpus * 1000.0) / 10.0;
            }
        } catch (Exception ignored) {
            // 保留 0
        }
        long memUsage = statistics.getMemoryStats() == null || statistics.getMemoryStats().getUsage() == null
                ? 0 : statistics.getMemoryStats().getUsage();
        long memLimit = statistics.getMemoryStats() == null || statistics.getMemoryStats().getLimit() == null
                ? 0 : statistics.getMemoryStats().getLimit();
        long netRx = 0;
        long netTx = 0;
        if (statistics.getNetworks() != null) {
            for (Map.Entry<String, StatisticNetworksConfig> entry : statistics.getNetworks().entrySet()) {
                netRx += entry.getValue().getRxBytes() == null ? 0 : entry.getValue().getRxBytes();
                netTx += entry.getValue().getTxBytes() == null ? 0 : entry.getValue().getTxBytes();
            }
        }
        long blockRead = 0;
        long blockWrite = 0;
        if (statistics.getBlkioStats() != null && statistics.getBlkioStats().getIoServiceBytesRecursive() != null) {
            for (BlkioStatEntry entry : statistics.getBlkioStats().getIoServiceBytesRecursive()) {
                if ("read".equalsIgnoreCase(entry.getOp())) {
                    blockRead += entry.getValue() == null ? 0 : entry.getValue();
                } else if ("write".equalsIgnoreCase(entry.getOp())) {
                    blockWrite += entry.getValue() == null ? 0 : entry.getValue();
                }
            }
        }
        long pids = statistics.getPidsStats() != null && statistics.getPidsStats().getCurrent() != null
                ? statistics.getPidsStats().getCurrent() : (statistics.getNumProcs() == null ? 0 : statistics.getNumProcs());
        return new ContainerView(container.getId(), name, cpu, memUsage, memLimit, netRx, netTx, blockRead, blockWrite, pids);
    }

    private HostView collectHost() {
        Double cpu = null;
        Long memTotal = null;
        Long memUsed = null;
        Long diskTotal = null;
        Long diskUsed = null;
        try {
            if (Files.exists(Path.of("/proc/stat"))) {
                long[] first = readCpu();
                Thread.sleep(200);
                long[] second = readCpu();
                long total = second[0] - first[0];
                long idle = second[1] - first[1];
                if (total > 0) {
                    cpu = Math.round((1.0 - (double) idle / total) * 1000.0) / 10.0;
                }
            }
            if (Files.exists(Path.of("/proc/meminfo"))) {
                long visible = 0;
                long total = 0;
                for (String line : Files.readAllLines(Path.of("/proc/meminfo"), StandardCharsets.UTF_8)) {
                    if (line.startsWith("MemTotal:")) {
                        total = parseKb(line) * 1024;
                    } else if (line.startsWith("MemAvailable:")) {
                        visible = parseKb(line) * 1024;
                    }
                }
                if (total > 0) {
                    memTotal = total;
                    memUsed = Math.max(total - visible, 0);
                }
            }
            FileStore store = Files.getFileStore(dataDir);
            diskTotal = store.getTotalSpace();
            diskUsed = Math.max(diskTotal - store.getUsableSpace(), 0);
        } catch (Exception ignored) {
            // 非 Linux 环境部分指标不可用
        }
        return new HostView(cpu, memTotal, memUsed, diskTotal, diskUsed);
    }

    private long[] readCpu() throws Exception {
        String[] parts = Files.readAllLines(Path.of("/proc/stat"), StandardCharsets.UTF_8).get(0).trim().split("\\s+");
        long total = 0;
        long idle = 0;
        for (int i = 1; i < parts.length && i <= 8; i++) {
            long value = Long.parseLong(parts[i]);
            total += value;
            if (i == 4 || i == 5) {
                idle += value;
            }
        }
        return new long[]{total, idle};
    }

    private long parseKb(String line) {
        for (String part : line.split("\\s+")) {
            if (part.matches("\\d+")) {
                return Long.parseLong(part);
            }
        }
        return 0;
    }

    public record HostView(Double cpuPercent, Long memTotal, Long memUsed, Long diskTotal, Long diskUsed) {
    }

    public record ContainerView(String containerId, String containerName, Double cpuPercent,
                                Long memUsage, Long memLimit, Long netRx, Long netTx,
                                Long blockRead, Long blockWrite, Long pids) {
    }
}
