package com.dockerpilot.docker.dashboard;

import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.Info;
import com.github.dockerjava.api.model.Version;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.nio.file.FileStore;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DashboardService {

    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);
    private static final Pattern EXIT_PATTERN = Pattern.compile("Exited \\((\\d+)\\)");

    private final DockerClientFactory clientFactory;
    private final Path dataDir;

    public DashboardService(DockerClientFactory clientFactory,
                            @Value("${dockerpilot.data-dir}") String dataDir) {
        this.clientFactory = clientFactory;
        this.dataDir = Path.of(dataDir).toAbsolutePath().normalize();
    }

    public DashboardSummary summary() {
        DashboardSummary summary = new DashboardSummary();
        try {
            DockerClient client = clientFactory.getClient();
            client.pingCmd().exec();
            Version version = client.versionCmd().exec();
            summary.setConnected(true);
            summary.setEngineVersion(version.getVersion());
            summary.setApiVersion(version.getApiVersion());

            Info info = client.infoCmd().exec();
            summary.setOsType(info.getOsType());
            summary.setOsVersion(info.getOperatingSystem());
            summary.setArchitecture(info.getArchitecture());
            summary.setKernelVersion(info.getKernelVersion());
            summary.setCpuCount(info.getNCPU());

            List<Container> containers = client.listContainersCmd().withShowAll(true).exec();
            summary.setContainerTotal(containers.size());
            summary.setContainersRunning((int) containers.stream().filter(c -> "running".equals(c.getState())).count());
            summary.setContainersStopped((int) containers.stream().filter(c -> "exited".equals(c.getState())).count());
            summary.setContainersPaused((int) containers.stream().filter(c -> "paused".equals(c.getState())).count());
            summary.setImageCount(client.listImagesCmd().exec().size());
            summary.setNetworkCount(client.listNetworksCmd().exec().size());
            var volumes = client.listVolumesCmd().exec().getVolumes();
            summary.setVolumeCount(volumes == null ? 0 : volumes.size());
            summary.setRecentExited(containers.stream()
                    .filter(c -> "exited".equals(c.getState()))
                    .filter(c -> {
                        Matcher matcher = EXIT_PATTERN.matcher(c.getStatus() == null ? "" : c.getStatus());
                        return matcher.find() && !"0".equals(matcher.group(1));
                    })
                    .limit(5)
                    .map(c -> {
                        DashboardSummary.ExitedContainer item = new DashboardSummary.ExitedContainer();
                        item.setId(c.getId());
                        item.setName(c.getNames() != null && c.getNames().length > 0
                                ? c.getNames()[0].replaceFirst("^/", "") : c.getId());
                        item.setStatus(c.getStatus());
                        return item;
                    })
                    .toList());

            fillHostMetrics(summary, info);
            fillDiskMetrics(summary);
        } catch (Exception ex) {
            summary.setConnected(false);
            summary.setError(ex.getMessage());
        }
        return summary;
    }

    private void fillHostMetrics(DashboardSummary summary, Info info) {
        try {
            if (Files.exists(Path.of("/proc/meminfo"))) {
                long memTotal = 0;
                long memAvailable = 0;
                for (String line : Files.readAllLines(Path.of("/proc/meminfo"), StandardCharsets.UTF_8)) {
                    if (line.startsWith("MemTotal:")) {
                        memTotal = parseKilobytes(line);
                    } else if (line.startsWith("MemAvailable:")) {
                        memAvailable = parseKilobytes(line);
                    }
                }
                if (memTotal > 0) {
                    summary.setMemTotal(memTotal);
                    summary.setMemUsed(Math.max(memTotal - memAvailable, 0));
                }
            }
            if (summary.getMemTotal() == null && info.getMemTotal() != null) {
                summary.setMemTotal(info.getMemTotal());
            }
            if (Files.exists(Path.of("/proc/stat"))) {
                long[] first = readCpuStat();
                Thread.sleep(200);
                long[] second = readCpuStat();
                long total = second[0] - first[0];
                long idle = second[1] - first[1];
                if (total > 0) {
                    summary.setCpuPercent(Math.round((1.0 - (double) idle / total) * 1000.0) / 10.0);
                }
            }
        } catch (Exception ex) {
            log.debug("Host metrics unavailable: {}", ex.getMessage());
        }
    }

    private void fillDiskMetrics(DashboardSummary summary) {
        try {
            FileStore store = Files.getFileStore(dataDir);
            long total = store.getTotalSpace();
            long usable = store.getUsableSpace();
            summary.setDiskTotal(total);
            summary.setDiskUsed(Math.max(total - usable, 0));
        } catch (Exception ex) {
            log.debug("Disk metrics unavailable: {}", ex.getMessage());
        }
    }

    private long parseKilobytes(String line) {
        String[] parts = line.split("\\s+");
        for (int i = 1; i < parts.length; i++) {
            if (parts[i].matches("\\d+")) {
                return Long.parseLong(parts[i]) * 1024;
            }
        }
        return 0;
    }

    private long[] readCpuStat() throws Exception {
        String line = Files.readAllLines(Path.of("/proc/stat"), StandardCharsets.UTF_8).get(0);
        String[] parts = line.trim().split("\\s+");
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
}
