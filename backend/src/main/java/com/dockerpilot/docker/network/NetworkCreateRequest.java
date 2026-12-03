package com.dockerpilot.docker.network;

import jakarta.validation.constraints.NotBlank;

public class NetworkCreateRequest {

    @NotBlank(message = "网络名称不能为空")
    private String name;
    private String driver = "bridge";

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
