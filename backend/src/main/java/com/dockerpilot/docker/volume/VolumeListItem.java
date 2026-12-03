package com.dockerpilot.docker.volume;

public record VolumeListItem(String name, String driver, String mountpoint, String scope) {
}
