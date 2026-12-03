package com.dockerpilot.docker.network;

import com.dockerpilot.docker.volume.ContainerRef;

import java.util.List;

public record NetworkDetail(String id, String name, String driver, String scope,
                            Boolean internal, Boolean attachable, String subnet, String gateway,
                            List<ContainerRef> containers) {
}
