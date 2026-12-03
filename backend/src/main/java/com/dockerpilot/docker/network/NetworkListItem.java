package com.dockerpilot.docker.network;

public record NetworkListItem(String id, String name, String driver, String scope,
                              String subnet, String gateway, int containerCount) {
}
