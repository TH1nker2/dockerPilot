package com.dockerpilot.docker.compose.dto;

public class ComposeValidateResult {

    private boolean valid;
    private int exitCode;
    private String output;

    public ComposeValidateResult() {
    }

    public ComposeValidateResult(boolean valid, int exitCode, String output) {
        this.valid = valid;
        this.exitCode = exitCode;
        this.output = output;
    }

    public boolean isValid() {
        return valid;
    }

    public void setValid(boolean valid) {
        this.valid = valid;
    }

    public int getExitCode() {
        return exitCode;
    }

    public void setExitCode(int exitCode) {
        this.exitCode = exitCode;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }
}
