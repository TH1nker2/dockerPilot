package com.dockerpilot.docker.volume;

import jakarta.validation.constraints.NotBlank;

public class VolumeCreateRequest {

    @NotBlank(message = "数据卷名称不能为空")
    private String name;
    private String driver = "local";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDriver() {
        return driver;
    }

    public void setDriver(String driver) {
        this.driver = driver;
    }
}
