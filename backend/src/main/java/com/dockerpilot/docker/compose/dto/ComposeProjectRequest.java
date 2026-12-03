package com.dockerpilot.docker.compose.dto;

import jakarta.validation.constraints.NotBlank;

public class ComposeProjectRequest {

    @NotBlank(message = "项目名称不能为空")
    private String name;
    private String description;
    @NotBlank(message = "Compose YAML 不能为空")
    private String yaml;
    private String env;
    private String source;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getYaml() {
        return yaml;
    }

    public void setYaml(String yaml) {
        this.yaml = yaml;
    }

    public String getEnv() {
        return env;
    }

    public void setEnv(String env) {
        this.env = env;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }
}
