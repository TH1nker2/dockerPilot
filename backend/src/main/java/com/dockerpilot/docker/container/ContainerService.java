package com.dockerpilot.docker.container;

import com.dockerpilot.common.BusinessException;
import com.dockerpilot.common.ErrorCode;
import com.dockerpilot.common.PageResult;
import com.dockerpilot.audit.AuditService;
import com.dockerpilot.docker.DockerClientFactory;
import com.dockerpilot.security.SelfContainerGuard;
import com.github.dockerjava.api.DockerClient;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.CreateContainerResponse;
import com.github.dockerjava.api.command.InspectContainerResponse;
import com.github.dockerjava.api.command.LogContainerCmd;
import com.github.dockerjava.api.exception.DockerException;
import com.github.dockerjava.api.exception.NotFoundException;
import com.github.dockerjava.api.model.Bind;
import com.github.dockerjava.api.model.Container;
import com.github.dockerjava.api.model.ContainerPort;
import com.github.dockerjava.api.model.ExposedPort;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.HostConfig;
import com.github.dockerjava.api.model.InternetProtocol;
import com.github.dockerjava.api.model.Ports;
import com.github.dockerjava.api.model.RestartPolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class ContainerService {

    private final DockerClientFactory clientFactory;
    private final Executor taskExecutor;
    private final AuditService auditService;
    private final SelfContainerGuard selfGuard;

    public ContainerService(DockerClientFactory clientFactory,
                            @Qualifier("taskExecutor") Executor taskExecutor,
                            AuditService auditService,
                            SelfContainerGuard selfGuard) {
        this.clientFactory = clientFactory;
        this.taskExecutor = taskExecutor;
        this.auditService = auditService;
        this.selfGuard = selfGuard;
    }

    public PageResult<ContainerListItem> list(String search, String status, int page, int pageSize) {
        List<Container> containers = listAllContainers();
        List<ContainerListItem> items = new ArrayList<>();
        for (Container c : containers) {
            String name = first(c.getNames());
            name = name.startsWith("/") ? name.substring(1) : name;
            if (status != null && !status.isBlank() && !"all".equalsIgnoreCase(status)
                    && !status.equalsIgnoreCase(c.getState())) {
                continue;
            }
            if (search != null && !search.isBlank()) {
                String s = search.toLowerCase();
                boolean hit = contains(c.getId(), s) || contains(name, s) || contains(c.getImage(), s);
                if (!hit) {
                    continue;
                }
            }
            items.add(toItem(c));
        }
        int total = items.size();
        int safePage = Math.max(page, 1);
        int safePageSize = Math.min(Math.max(pageSize, 1), 200);
        int from = Math.min((safePage - 1) * safePageSize, total);
        int to = Math.min(from + safePageSize, total);
        return new PageResult<>(items.subList(from, to), total, safePage, safePageSize);
    }

    public List<ContainerListItem> listByImage(String imageId) {
        List<Container> containers = listAllContainers();
        List<ContainerListItem> items = new ArrayList<>();
        for (Container c : containers) {
            if (imageId != null && !imageId.isBlank()) {
                String containerImageId = c.getImageId();
                if (containerImageId == null
                        || !(containerImageId.equals(imageId)
                        || containerImageId.startsWith(imageId)
                        || imageId.startsWith(containerImageId))) {
                    continue;
                }
            }
            items.add(toItem(c));
        }
        return items;
    }

    public Map<String, Integer> countByImage() {
        Map<String, Integer> counts = new HashMap<>();
        for (Container container : listAllContainers()) {
            String imageId = container.getImageId();
            if (imageId != null && !imageId.isBlank()) {
                counts.merge(imageId, 1, Integer::sum);
            }
        }
        return counts;
    }

    private List<Container> listAllContainers() {
        return run(() -> clientFactory.getClient().listContainersCmd().withShowAll(true).exec());
    }

    public List<ContainerListItem> listByComposeProject(String projectName) {
        List<Container> containers = run(() -> clientFactory.getClient().listContainersCmd().withShowAll(true).exec());
        List<ContainerListItem> items = new ArrayList<>();
        for (Container c : containers) {
            String project = c.getLabels() == null ? null : c.getLabels().get("com.docker.compose.project");
            if (projectName != null && projectName.equals(project)) {
                items.add(toItem(c));
            }
        }
        return items;
    }

    private ContainerListItem toItem(Container c) {
        String name = first(c.getNames());
        name = name.startsWith("/") ? name.substring(1) : name;
        ContainerListItem item = new ContainerListItem();
        item.setId(c.getId());
        item.setSelf(selfGuard.isSelf(c));
        item.setName(name);
        item.setImage(c.getImage());
        item.setState(c.getState());
        item.setStatus(c.getStatus());
        item.setCreated(c.getCreated());
        item.setPorts(portsToString(c.getPorts()));
        item.setComposeProject(c.getLabels() == null ? null : c.getLabels().get("com.docker.compose.project"));
        return item;
    }

    public ContainerDetail inspect(String id) {
        InspectContainerResponse r = run(() -> clientFactory.getClient().inspectContainerCmd(id).exec());
        ContainerDetail d = new ContainerDetail();
        d.setId(r.getId());
        d.setName(stripSlash(r.getName()));
        d.setImage(r.getConfig() != null ? r.getConfig().getImage() : null);
        d.setImageId(r.getImageId());
        d.setState(r.getState() != null ? r.getState().getStatus() : null);
        d.setRunning(r.getState() != null ? r.getState().getRunning() : null);
        d.setCreated(r.getCreated());
        if (r.getConfig() != null) {
            d.setEnv(r.getConfig().getEnv() == null ? List.of() : Arrays.asList(r.getConfig().getEnv()));
            d.setCmd(r.getConfig().getCmd() == null ? List.of() : Arrays.asList(r.getConfig().getCmd()));
            d.setEntrypoint(r.getConfig().getEntrypoint() == null ? List.of() : Arrays.asList(r.getConfig().getEntrypoint()));
        }
        HostConfig hc = r.getHostConfig();
        if (hc != null) {
            d.setPorts(portBindingsToString(hc.getPortBindings()));
            d.setBinds(hc.getBinds() == null ? List.of() : Arrays.stream(hc.getBinds()).map(Bind::toString).toList());
            d.setRestartPolicy(hc.getRestartPolicy() != null ? hc.getRestartPolicy().getName() : null);
            d.setPrivileged(hc.getPrivileged());
        }
        if (r.getNetworkSettings() != null && r.getNetworkSettings().getNetworks() != null) {
            d.setNetworks(new ArrayList<>(r.getNetworkSettings().getNetworks().keySet()));
        } else {
            d.setNetworks(List.of());
        }
        if (r.getState() != null && r.getState().getHealth() != null) {
            d.setHealthStatus(r.getState().getHealth().getStatus());
        }
        return d;
    }

    public String create(ContainerCreateRequest req) {
        String target = req.getName() == null || req.getName().isBlank() ? req.getImage() : req.getName();
        return auditService.audit("container", "create", target, "image=" + req.getImage(), () -> doCreate(req));
    }

    private String doCreate(ContainerCreateRequest req) {
        DockerClient client = clientFactory.getClient();
        com.github.dockerjava.api.command.CreateContainerCmd cmd = client.createContainerCmd(req.getImage());
        if (req.getName() != null && !req.getName().isBlank()) {
            cmd.withName(req.getName());
        }
        if (req.getCommand() != null && !req.getCommand().isBlank()) {
            cmd.withCmd(req.getCommand().trim().split("\\s+"));
        }
        if (req.getEntrypoint() != null && !req.getEntrypoint().isBlank()) {
            cmd.withEntrypoint(req.getEntrypoint().trim().split("\\s+"));
        }
        if (req.getEnv() != null && !req.getEnv().isEmpty()) {
            cmd.withEnv(req.getEnv());
        }
        if (req.getNetwork() != null && !req.getNetwork().isBlank()) {
            cmd.withNetworkMode(req.getNetwork());
        }
        List<ExposedPort> exposedPorts = new ArrayList<>();
        Ports portBindings = new Ports();
        if (req.getPorts() != null) {
            for (String raw : req.getPorts()) {
                PortSpec spec = parsePort(raw);
                exposedPorts.add(spec.exposedPort);
                if (spec.binding != null) {
                    portBindings.bind(spec.exposedPort, spec.binding);
                }
            }
        }
        if (!exposedPorts.isEmpty()) {
            cmd.withExposedPorts(exposedPorts);
        }
        List<Bind> binds = new ArrayList<>();
        if (req.getBinds() != null) {
            for (String raw : req.getBinds()) {
                binds.add(Bind.parse(raw));
            }
        }
        HostConfig hostConfig = HostConfig.newHostConfig()
                .withPortBindings(portBindings)
                .withBinds(binds)
                .withRestartPolicy(RestartPolicy.parse(req.getRestartPolicy() == null ? "no" : req.getRestartPolicy()))
                .withPrivileged(Boolean.TRUE.equals(req.getPrivileged()));
        if (req.getDns() != null && !req.getDns().isEmpty()) {
            hostConfig.withDns(req.getDns());
        }
        if (req.getCpuLimit() != null && req.getCpuLimit() > 0) {
            hostConfig.withNanoCPUs((long) (req.getCpuLimit() * 1_000_000_000L));
        }
        if (req.getMemoryLimit() != null && req.getMemoryLimit() > 0) {
            hostConfig.withMemory(req.getMemoryLimit());
        }
        cmd.withHostConfig(hostConfig);
        CreateContainerResponse response = run(cmd::exec);
        return response.getId();
    }

    public void start(String id) {
        auditService.auditVoid("container", "start", id, null,
                () -> {
                    String targetId = selfGuard.assertNotSelf(id);
                    run(() -> clientFactory.getClient().startContainerCmd(targetId).exec());
                });
    }

    public void stop(String id) {
        auditService.auditVoid("container", "stop", id, null, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().stopContainerCmd(targetId).withTimeout(10).exec());
        });
    }

    public void restart(String id) {
        auditService.auditVoid("container", "restart", id, null, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().restartContainerCmd(targetId).exec());
        });
    }

    public void pause(String id) {
        auditService.auditVoid("container", "pause", id, null, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().pauseContainerCmd(targetId).exec());
        });
    }

    public void unpause(String id) {
        auditService.auditVoid("container", "resume", id, null, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().unpauseContainerCmd(targetId).exec());
        });
    }

    public void kill(String id) {
        auditService.auditVoid("container", "kill", id, null, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().killContainerCmd(targetId).exec());
        });
    }

    public void remove(String id, boolean force) {
        auditService.auditVoid("container", "remove", id, "force=" + force, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().removeContainerCmd(targetId).withForce(force).withRemoveVolumes(false).exec());
        });
    }

    public void rename(String id, String newName) {
        auditService.auditVoid("container", "rename", id, "newName=" + newName, () -> {
            String targetId = selfGuard.assertNotSelf(id);
            run(() -> clientFactory.getClient().renameContainerCmd(targetId).withName(newName).exec());
        });
    }

    public SseEmitter streamLogs(String id, Integer tail, boolean timestamps) {
        SseEmitter emitter = new SseEmitter(0L);
        DockerClient client = clientFactory.getClient();
        AtomicBoolean closed = new AtomicBoolean();
        ResultCallback.Adapter<Frame> callback = new ResultCallback.Adapter<>() {
            @Override
            public void onStart(Closeable stream) {
                super.onStart(stream);
                if (closed.get()) {
                    closeLogCallback(this);
                }
            }

            @Override
            public void onNext(Frame frame) {
                try {
                    byte[] payload = frame.getPayload();
                    emitter.send(SseEmitter.event().data(new String(payload, StandardCharsets.UTF_8)));
                } catch (IOException | IllegalStateException ex) {
                    closeLogCallback(this);
                }
            }

            @Override
            public void onComplete() {
                super.onComplete();
                emitter.complete();
            }

            @Override
            public void onError(Throwable error) {
                super.onError(error);
                emitter.completeWithError(error);
            }
        };
        Runnable close = () -> {
            if (closed.compareAndSet(false, true)) {
                closeLogCallback(callback);
            }
        };
        emitter.onCompletion(close);
        emitter.onError(error -> close.run());
        emitter.onTimeout(close);
        taskExecutor.execute(() -> {
            try {
                LogContainerCmd cmd = client.logContainerCmd(id)
                        .withStdOut(true)
                        .withStdErr(true)
                        .withFollowStream(true)
                        .withTimestamps(timestamps);
                if (tail == null || tail <= 0) {
                    cmd.withTailAll();
                } else {
                    cmd.withTail(tail);
                }
                // Flush response headers even when the container has no log output.
                emitter.send(SseEmitter.event().comment("connected"));
                cmd.exec(callback);
                keepLogStreamAlive(emitter, closed, close);
            } catch (Exception ex) {
                close.run();
                emitter.completeWithError(ex);
            }
        });
        return emitter;
    }

    private void keepLogStreamAlive(SseEmitter emitter, AtomicBoolean closed, Runnable close) {
        CompletableFuture.delayedExecutor(15, TimeUnit.SECONDS).execute(() -> {
            if (closed.get()) return;
            try {
                emitter.send(SseEmitter.event().comment("keepalive"));
                keepLogStreamAlive(emitter, closed, close);
            } catch (IOException | IllegalStateException ex) {
                close.run();
            }
        });
    }

    private static void closeLogCallback(ResultCallback.Adapter<Frame> callback) {
        try {
            callback.close();
        } catch (IOException ignored) {
            // The Docker log stream may have disconnected already.
        }
    }

    public String downloadLogs(String id, Integer tail) {
        StringBuilder output = new StringBuilder();
        DockerClient client = clientFactory.getClient();
        try {
            LogContainerCmd cmd = client.logContainerCmd(id)
                    .withStdOut(true)
                    .withStdErr(true)
                    .withTimestamps(true);
            if (tail == null || tail <= 0) {
                cmd.withTailAll();
            } else {
                cmd.withTail(tail);
            }
            cmd.exec(new ResultCallback.Adapter<Frame>() {
                @Override
                public void onNext(Frame frame) {
                    output.append(new String(frame.getPayload(), StandardCharsets.UTF_8));
                }
            }).awaitCompletion();
            return output.toString();
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        }
    }

    private static class PortSpec {
        private final ExposedPort exposedPort;
        private final Ports.Binding binding;

        private PortSpec(ExposedPort exposedPort, Ports.Binding binding) {
            this.exposedPort = exposedPort;
            this.binding = binding;
        }
    }

    private PortSpec parsePort(String raw) {
        String s = raw.trim();
        String proto = "tcp";
        if (s.contains("/")) {
            int slash = s.indexOf('/');
            proto = s.substring(slash + 1).toLowerCase();
            s = s.substring(0, slash);
        }
        InternetProtocol protocol = switch (proto) {
            case "udp" -> InternetProtocol.UDP;
            case "sctp" -> InternetProtocol.SCTP;
            default -> InternetProtocol.TCP;
        };
        String[] parts = s.split(":");
        try {
            if (parts.length == 1) {
                return new PortSpec(new ExposedPort(Integer.parseInt(parts[0]), protocol), null);
            }
            if (parts.length == 2) {
                int hostPort = Integer.parseInt(parts[0]);
                int containerPort = Integer.parseInt(parts[1]);
                return new PortSpec(new ExposedPort(containerPort, protocol), Ports.Binding.bindPort(hostPort));
            }
            if (parts.length == 3) {
                String hostIp = parts[0];
                int hostPort = Integer.parseInt(parts[1]);
                int containerPort = Integer.parseInt(parts[2]);
                return new PortSpec(new ExposedPort(containerPort, protocol), Ports.Binding.bindIpAndPort(hostIp, hostPort));
            }
        } catch (NumberFormatException ignored) {
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "无法解析端口映射: " + raw);
    }

    private String portsToString(ContainerPort[] ports) {
        if (ports == null || ports.length == 0) {
            return "";
        }
        List<String> list = new ArrayList<>();
        for (ContainerPort p : ports) {
            String type = p.getType() == null ? "tcp" : p.getType();
            if (p.getPublicPort() != null) {
                String ip = p.getIp() == null ? "0.0.0.0" : p.getIp();
                list.add(ip + ":" + p.getPublicPort() + "->" + p.getPrivatePort() + "/" + type);
            } else {
                list.add(p.getPrivatePort() + "/" + type);
            }
        }
        return String.join(", ", list);
    }

    private List<String> portBindingsToString(Ports ports) {
        if (ports == null || ports.getBindings() == null) {
            return List.of();
        }
        List<String> list = new ArrayList<>();
        ports.getBindings().forEach((exposed, bindings) -> {
            if (bindings == null) {
                return;
            }
            for (Ports.Binding b : bindings) {
                String hostIp = b.getHostIp() == null ? "0.0.0.0" : b.getHostIp();
                String hostPort = b.getHostPortSpec() == null ? "" : b.getHostPortSpec();
                String proto = exposed.getProtocol() == null ? "tcp" : exposed.getProtocol().name().toLowerCase();
                list.add(hostIp + ":" + hostPort + "->" + exposed.getPort() + "/" + proto);
            }
        });
        return list;
    }

    private String first(String[] values) {
        return values != null && values.length > 0 ? values[0] : "";
    }

    private String stripSlash(String name) {
        return name != null && name.startsWith("/") ? name.substring(1) : name;
    }

    private boolean contains(String value, String lower) {
        return value != null && value.toLowerCase().contains(lower);
    }

    private <T> T run(ThrowingSupplier<T> supplier) {
        try {
            return supplier.get();
        } catch (NotFoundException ex) {
            throw new BusinessException(ErrorCode.NOT_FOUND, ex.getMessage());
        } catch (DockerException ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.DOCKER_UNAVAILABLE, ex.getMessage());
        }
    }

    @FunctionalInterface
    private interface ThrowingSupplier<T> {
        T get() throws Exception;
    }
}
