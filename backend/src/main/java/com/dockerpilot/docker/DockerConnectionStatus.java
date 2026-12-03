package com.dockerpilot.docker;

public class DockerConnectionStatus {

    private boolean connected;
    private String engineVersion;
    private String apiVersion;
    private String error;

    public DockerConnectionStatus() {
    }

    public DockerConnectionStatus(boolean connected, String engineVersion, String apiVersion, String error) {
        this.connected = connected;
        this.engineVersion = engineVersion;
        this.apiVersion = apiVersion;
        this.error = error;
    }

    public static DockerConnectionStatus connected(String engineVersion, String apiVersion) {
        return new DockerConnectionStatus(true, engineVersion, apiVersion, null);
    }

    public static DockerConnectionStatus unavailable(String error) {
        return new DockerConnectionStatus(false, null, null, error);
    }

    public boolean isConnected() {
        return connected;
    }

    public void setConnected(boolean connected) {
        this.connected = connected;
    }

    public String getEngineVersion() {
        return engineVersion;
    }

    public void setEngineVersion(String engineVersion) {
        this.engineVersion = engineVersion;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public void setApiVersion(String apiVersion) {
        this.apiVersion = apiVersion;
    }

    public String getError() {
        return error;
    }

    public void setError(String error) {
        this.error = error;
    }
}
