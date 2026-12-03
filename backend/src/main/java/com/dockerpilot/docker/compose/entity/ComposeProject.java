package com.dockerpilot.docker.compose.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

@TableName("docker_compose_project")
public class ComposeProject {

    @TableId(type = IdType.AUTO)
    private Long id;
    private String projectName;
    private String description;
    private String projectDir;
    private String composeFilePath;
    private String envFilePath;
    private String source;
    private Integer serviceCount;
    private String lastDeployedAt;
    private String createdAt;
    private String updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getProjectDir() {
        return projectDir;
    }

    public void setProjectDir(String projectDir) {
        this.projectDir = projectDir;
    }

    public String getComposeFilePath() {
        return composeFilePath;
    }

    public void setComposeFilePath(String composeFilePath) {
        this.composeFilePath = composeFilePath;
    }

    public String getEnvFilePath() {
        return envFilePath;
    }

    public void setEnvFilePath(String envFilePath) {
        this.envFilePath = envFilePath;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public Integer getServiceCount() {
        return serviceCount;
    }

    public void setServiceCount(Integer serviceCount) {
        this.serviceCount = serviceCount;
    }

    public String getLastDeployedAt() {
        return lastDeployedAt;
    }

    public void setLastDeployedAt(String lastDeployedAt) {
        this.lastDeployedAt = lastDeployedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
