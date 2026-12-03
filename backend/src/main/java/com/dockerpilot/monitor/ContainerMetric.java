package com.dockerpilot.monitor;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("docker_container_metric")
public class ContainerMetric {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String containerId;
    private String containerName;
    private Double cpuPercent;
    private Long memUsage;
    private Long memLimit;
    private Long netRx;
    private Long netTx;
    private Long blockRead;
    private Long blockWrite;
    private Long pids;
    private String sampledAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getContainerId() { return containerId; }
    public void setContainerId(String containerId) { this.containerId = containerId; }
    public String getContainerName() { return containerName; }
    public void setContainerName(String containerName) { this.containerName = containerName; }
    public Double getCpuPercent() { return cpuPercent; }
    public void setCpuPercent(Double cpuPercent) { this.cpuPercent = cpuPercent; }
    public Long getMemUsage() { return memUsage; }
    public void setMemUsage(Long memUsage) { this.memUsage = memUsage; }
    public Long getMemLimit() { return memLimit; }
    public void setMemLimit(Long memLimit) { this.memLimit = memLimit; }
    public Long getNetRx() { return netRx; }
    public void setNetRx(Long netRx) { this.netRx = netRx; }
    public Long getNetTx() { return netTx; }
    public void setNetTx(Long netTx) { this.netTx = netTx; }
    public Long getBlockRead() { return blockRead; }
    public void setBlockRead(Long blockRead) { this.blockRead = blockRead; }
    public Long getBlockWrite() { return blockWrite; }
    public void setBlockWrite(Long blockWrite) { this.blockWrite = blockWrite; }
    public Long getPids() { return pids; }
    public void setPids(Long pids) { this.pids = pids; }
    public String getSampledAt() { return sampledAt; }
    public void setSampledAt(String sampledAt) { this.sampledAt = sampledAt; }
}
