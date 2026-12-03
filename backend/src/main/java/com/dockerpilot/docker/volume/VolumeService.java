package com.dockerpilot.docker.volume;

import com.dockerpilot.audit.AuditService;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.ContainerMount;
import com.github.dockerjava.api.command.InspectVolumeResponse;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class VolumeService {

    private final DockerClientFactory clientFactory;
    private final AuditService auditService;

    public VolumeService(DockerClientFactory clientFactory, AuditService auditService) {
        this.clientFactory = clientFactory;
        this.auditService = auditService;
    }

    public List<VolumeListItem> list(String search) {
        var response = clientFactory.getClient().listVolumesCmd().exec();
        List<InspectVolumeResponse> volumes = response.getVolumes() == null ? List.of() : response.getVolumes();
        return volumes.stream()
                .filter(v -> search == null || search.isBlank()
                        || (v.getName() != null && v.getName().toLowerCase().contains(search.toLowerCase())))
                .map(v -> new VolumeListItem(v.getName(), v.getDriver(), v.getMountpoint(), null))
                .toList();
    }

    public VolumeDetail detail(String name) {
        InspectVolumeResponse v = clientFactory.getClient().inspectVolumeCmd(name).exec();
        return new VolumeDetail(v.getName(), v.getDriver(), v.getMountpoint(), null,
                v.getLabels(), v.getOptions(), containersUsing(name));
    }

    public String create(VolumeCreateRequest request) {
        String driver = request.getDriver() == null || request.getDriver().isBlank() ? "local" : request.getDriver();
        return auditService.audit("volume", "create", request.getName(), "driver=" + driver,
                () -> clientFactory.getClient().createVolumeCmd()
                        .withName(request.getName())
                        .withDriver(driver)
                        .exec()
                        .getName());
    }

    public void remove(String name, boolean force) {
        auditService.auditVoid("volume", "remove", name, "force=" + force, () -> {
            List<ContainerRef> used = containersUsing(name);
            if (!force && !used.isEmpty()) {
                throw new BusinessException(ErrorCode.CONFLICT,
                        "数据卷正在被容器使用：" + used.stream().map(ContainerRef::name).toList());
            }
            clientFactory.getClient().removeVolumeCmd(name).exec();
        });
    }

    public List<ContainerRef> containersUsing(String name) {
        List<Container> containers = clientFactory.getClient().listContainersCmd().withShowAll(true).exec();
        List<ContainerRef> result = new ArrayList<>();
        for (Container container : containers) {
            if (container.getMounts() == null) {
                continue;
            }
            for (ContainerMount mount : container.getMounts()) {
                if (name.equals(mount.getName())) {
                    String containerName = container.getNames() != null && container.getNames().length > 0
                            ? container.getNames()[0].replaceFirst("^/", "") : container.getId();
                    result.add(new ContainerRef(container.getId(), containerName));
                    break;
                }
            }
        }
        return result;
    }
}
