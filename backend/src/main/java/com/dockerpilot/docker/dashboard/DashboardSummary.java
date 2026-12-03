package com.dockerpilot.docker.dashboard;

import java.util.ArrayList;
import java.util.List;

public class DashboardSummary {

    private boolean connected;
    private String engineVersion;
    private String apiVersion;
    private String error;
    private String osType;
    private String osVersion;
    private String architecture;
    private String kernelVersion;
    private Integer cpuCount;
    private int containerTotal;
    private int containersRunning;
    private int containersStopped;
    private int containersPaused;
    private int imageCount;
    private int networkCount;
    private int volumeCount;
    private Double cpuPercent;
    private Long memTotal;
    private Long memUsed;
    private Long diskTotal;
    private Long diskUsed;
    private List<ExitedContainer> recentExited = new ArrayList<>();

    public static class ExitedContainer {
        private String id;
        private String name;
        private String status;

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public String getEngineVersion() {
        return engineVersion;
    }

    public void setEngineVersion(String engineVersion) {
        this.engineVersion = engineVersion;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
        this.apiVersion = apiVersion;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }

    public String getOsType() {
        return osType;
    }

    public void setOsType(String osType) {
        this.osType = osType;
    }

    public String getOsVersion() {
        return osVersion;
    }

    public void setOsVersion(String osVersion) {
        this.osVersion = osVersion;
    }

    public String getArchitecture() {
        return architecture;
    }

    public void setArchitecture(String architecture) {
        this.architecture = architecture;
    }

    public String getKernelVersion() {
        return kernelVersion;
    }

    public void setKernelVersion(String kernelVersion) {
        this.kernelVersion = kernelVersion;
    }

    public Integer getCpuCount() {
        return cpuCount;
    }

    public void setCpuCount(Integer cpuCount) {
        this.cpuCount = cpuCount;
    }

    public int getContainerTotal() {
        return containerTotal;
    }

    public void setContainerTotal(int containerTotal) {
        this.containerTotal = containerTotal;
    }

    public int getContainersRunning() {
        return containersRunning;
    }

    public void setContainersRunning(int containersRunning) {
        this.containersRunning = containersRunning;
    }

    public int getContainersStopped() {
        return containersStopped;
    }

    public void setContainersStopped(int containersStopped) {
        this.containersStopped = containersStopped;
    }

    public int getContainersPaused() {
        return containersPaused;
    }

    public void setContainersPaused(int containersPaused) {
        this.containersPaused = containersPaused;
    }

    public int getImageCount() {
        return imageCount;
    }

    public void setImageCount(int imageCount) {
        this.imageCount = imageCount;
    }

    public int getNetworkCount() {
        return networkCount;
    }

    public void setNetworkCount(int networkCount) {
        this.networkCount = networkCount;
    }

    public int getVolumeCount() {
        return volumeCount;
    }

    public void setVolumeCount(int volumeCount) {
        this.volumeCount = volumeCount;
    }

    public Double getCpuPercent() {
        return cpuPercent;
    }

    public void setCpuPercent(Double cpuPercent) {
        this.cpuPercent = cpuPercent;
    }

    public Long getMemTotal() {
        return memTotal;
    }

    public void setMemTotal(Long memTotal) {
        this.memTotal = memTotal;
    }

    public Long getMemUsed() {
        return memUsed;
    }

    public void setMemUsed(Long memUsed) {
        this.memUsed = memUsed;
    }

    public Long getDiskTotal() {
        return diskTotal;
    }

    public void setDiskTotal(Long diskTotal) {
        this.diskTotal = diskTotal;
    }

    public Long getDiskUsed() {
        return diskUsed;
    }

    public void setDiskUsed(Long diskUsed) {
        this.diskUsed = diskUsed;
    }

    public List<ExitedContainer> getRecentExited() {
        return recentExited;
    }

    public void setRecentExited(List<ExitedContainer> recentExited) {
        this.recentExited = recentExited;
    }
}
