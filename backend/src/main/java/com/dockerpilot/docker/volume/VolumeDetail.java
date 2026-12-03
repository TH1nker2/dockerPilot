package com.dockerpilot.docker.volume;

import java.util.List;
import java.util.Map;

public record VolumeDetail(String name, String driver, String mountpoint, String scope,
                           Map<String, String> labels, Map<String, String> options,
                           List<ContainerRef> containers) {
}
