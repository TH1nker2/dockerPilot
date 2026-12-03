package com.dockerpilot.docker.image;

import jakarta.validation.constraints.NotBlank;

public class ImageTagRequest {

    @NotBlank(message = "镜像 ID 不能为空")
    private String imageId;
    @NotBlank(message = "目标仓库不能为空")
    private String repository;
    private String tag = "latest";

    public String getImageId() {
        return imageId;
    }

    public void setImageId(String imageId) {
        this.imageId = imageId;
    }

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
