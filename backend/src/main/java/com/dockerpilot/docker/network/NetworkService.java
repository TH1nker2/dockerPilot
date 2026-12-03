package com.dockerpilot.docker.network;

import com.dockerpilot.audit.AuditService;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.docker.volume.ContainerRef;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.model.Network;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NetworkService {

    private final DockerClientFactory clientFactory;
    private final AuditService auditService;

    public NetworkService(DockerClientFactory clientFactory, AuditService auditService) {
        this.clientFactory = clientFactory;
        this.auditService = auditService;
    }

    public List<NetworkListItem> list(String search) {
        return clientFactory.getClient().listNetworksCmd().exec().stream()
                .filter(n -> matches(search, n.getId(), n.getName()))
                .map(this::toItem)
                .toList();
    }

    public NetworkDetail detail(String id) {
        Network n = clientFactory.getClient().inspectNetworkCmd().withNetworkId(id).exec();
        List<ContainerRef> containers = n.getContainers() == null ? List.of()
                : n.getContainers().entrySet().stream()
                .map(e -> new ContainerRef(e.getKey(), e.getValue().getName()))
                .toList();
        return new NetworkDetail(n.getId(), n.getName(), n.getDriver(), n.getScope(),
                n.getInternal(), null, subnet(n), gateway(n), containers);
    }

    public String create(NetworkCreateRequest request) {
        String driver = request.getDriver() == null || request.getDriver().isBlank() ? "bridge" : request.getDriver();
        return auditService.audit("network", "create", request.getName(), "driver=" + driver,
                () -> clientFactory.getClient().createNetworkCmd()
                        .withName(request.getName())
                        .withDriver(driver)
                        .exec()
                        .getId());
    }

    public void remove(String id) {
        auditService.auditVoid("network", "remove", id, null,
                () -> clientFactory.getClient().removeNetworkCmd(id).exec());
    }

    public void connect(String networkId, String containerId) {
        auditService.auditVoid("network", "connect", networkId, "containerId=" + containerId,
                () -> clientFactory.getClient().connectToNetworkCmd()
                        .withNetworkId(networkId)
                        .withContainerId(containerId)
                        .exec());
    }

    public void disconnect(String networkId, String containerId) {
        auditService.auditVoid("network", "disconnect", networkId, "containerId=" + containerId,
                () -> clientFactory.getClient().disconnectFromNetworkCmd()
                        .withNetworkId(networkId)
                        .withContainerId(containerId)
                        .exec());
    }

    private NetworkListItem toItem(Network n) {
        int count = n.getContainers() == null ? 0 : n.getContainers().size();
        return new NetworkListItem(n.getId(), n.getName(), n.getDriver(), n.getScope(),
                subnet(n), gateway(n), count);
    }

    private String subnet(Network n) {
        return n.getIpam() != null && n.getIpam().getConfig() != null && !n.getIpam().getConfig().isEmpty()
                ? n.getIpam().getConfig().get(0).getSubnet() : null;
    }

    private String gateway(Network n) {
        return n.getIpam() != null && n.getIpam().getConfig() != null && !n.getIpam().getConfig().isEmpty()
                ? n.getIpam().getConfig().get(0).getGateway() : null;
    }

    private boolean matches(String search, String... values) {
        if (search == null || search.isBlank()) {
            return true;
        }
        String s = search.toLowerCase();
        for (String value : values) {
            if (value != null && value.toLowerCase().contains(s)) {
                return true;
            }
        }
        return false;
    }
}
