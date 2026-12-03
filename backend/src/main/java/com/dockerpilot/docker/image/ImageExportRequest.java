package com.dockerpilot.docker.image;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class ImageExportRequest {

    @NotEmpty(message = "请选择要导出的镜像")
    private List<String> images;

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }
}
