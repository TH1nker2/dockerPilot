package com.dockerpilot.docker.image;

import jakarta.validation.constraints.NotBlank;

public class ImageRefRequest {

    @NotBlank(message = "镜像仓库地址不能为空")
    private String repository;
    private String tag = "latest";

    public String getRepository() {
        return repository;
    }

    public void setRepository(String repository) {
        this.repository = repository;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }
}
