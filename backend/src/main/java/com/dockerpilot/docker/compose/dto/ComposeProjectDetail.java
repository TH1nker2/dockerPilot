package com.dockerpilot.docker.compose.dto;

import com.dockerpilot.docker.compose.entity.ComposeProject;

import java.util.List;

public class ComposeProjectDetail {

    private ComposeProject project;
    private String yaml;
    private String env;
    private List<ComposeVersionSummary> versions;

    public ComposeProject getProject() {
        return project;
    }

    public void setProject(ComposeProject project) {
        this.project = project;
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

    public List<ComposeVersionSummary> getVersions() {
        return versions;
    }

    public void setVersions(List<ComposeVersionSummary> versions) {
        this.versions = versions;
    }
}
