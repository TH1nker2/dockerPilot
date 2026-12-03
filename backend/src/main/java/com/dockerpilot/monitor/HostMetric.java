package com.dockerpilot.monitor;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("docker_host_metric")
public class HostMetric {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Double cpuPercent;
    private Long memTotal;
    private Long memUsed;
    private Long diskTotal;
    private Long diskUsed;
    private String sampledAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Double getCpuPercent() { return cpuPercent; }
    public void setCpuPercent(Double cpuPercent) { this.cpuPercent = cpuPercent; }
    public Long getMemTotal() { return memTotal; }
    public void setMemTotal(Long memTotal) { this.memTotal = memTotal; }
    public Long getMemUsed() { return memUsed; }
    public void setMemUsed(Long memUsed) { this.memUsed = memUsed; }
    public Long getDiskTotal() { return diskTotal; }
    public void setDiskTotal(Long diskTotal) { this.diskTotal = diskTotal; }
    public Long getDiskUsed() { return diskUsed; }
    public void setDiskUsed(Long diskUsed) { this.diskUsed = diskUsed; }
    public String getSampledAt() { return sampledAt; }
    public void setSampledAt(String sampledAt) { this.sampledAt = sampledAt; }
}
