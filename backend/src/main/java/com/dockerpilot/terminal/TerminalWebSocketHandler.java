package com.dockerpilot.terminal;

import com.dockerpilot.audit.AuditService;
import com.dockerpilot.common.BusinessException;
import com.dockerpilot.security.SelfContainerGuard;
import com.dockerpilot.docker.DockerClientFactory;
import com.github.dockerjava.api.async.ResultCallback;
import com.github.dockerjava.api.command.ExecCreateCmdResponse;
import com.github.dockerjava.api.model.Frame;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class TerminalWebSocketHandler extends TextWebSocketHandler {

    private static final Pattern RESIZE = Pattern.compile("\"cols\":(\\d+).*\"rows\":(\\d+)");

    private final DockerClientFactory clientFactory;
    private final AuditService auditService;
    private final SelfContainerGuard selfGuard;
    private final Map<String, TerminalSession> sessions = new ConcurrentHashMap<>();

    public TerminalWebSocketHandler(DockerClientFactory clientFactory, AuditService auditService,
                                    SelfContainerGuard selfGuard) {
        this.clientFactory = clientFactory;
        this.auditService = auditService;
        this.selfGuard = selfGuard;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String containerId = containerId(session);
        try {
            String targetId = selfGuard.assertNotSelf(containerId);
            ExecCreateCmdResponse exec = clientFactory.getClient()
                    .execCreateCmd(targetId)
                    .withAttachStdin(true)
                    .withAttachStdout(true)
                    .withAttachStderr(true)
                    .withTty(true)
                    .withCmd("/bin/sh")
                    .exec();
            PipedOutputStream stdin = new PipedOutputStream();
            PipedInputStream input = new PipedInputStream(stdin, 8192);
            ResultCallback.Adapter<Frame> callback = clientFactory.getClient()
                    .execStartCmd(exec.getId())
                    .withDetach(false)
                    .withTty(true)
                    .withStdIn(input)
                    .exec(new ResultCallback.Adapter<Frame>() {
                        @Override
                        public void onNext(Frame frame) {
                            try {
                                session.sendMessage(new TextMessage(
                                        new String(frame.getPayload(), StandardCharsets.UTF_8)));
                            } catch (Exception ignored) {
                                // 客户端已断开
                            }
                        }
                    });
            sessions.put(session.getId(), new TerminalSession(containerId, exec.getId(), stdin, callback));
            auditService.record("container", "terminal-open", containerId,
                    "session=" + session.getId(), "SUCCESS", null, 0);
        } catch (BusinessException ex) {
            session.close(CloseStatus.POLICY_VIOLATION.withReason(ex.getMessage()));
        } catch (Exception ex) {
            session.close(CloseStatus.SERVER_ERROR.withReason("无法打开容器终端: " + ex.getMessage()));
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        TerminalSession terminal = sessions.get(session.getId());
        if (terminal == null) {
            return;
        }
        String payload = message.getPayload();
        if (payload.startsWith("{\"type\":\"resize\"")) {
            Matcher matcher = RESIZE.matcher(payload);
            if (matcher.find()) {
                int cols = Integer.parseInt(matcher.group(1));
                int rows = Integer.parseInt(matcher.group(2));
                clientFactory.getClient().resizeExecCmd(terminal.execId)
                        .withSize(cols, rows).exec();
            }
            return;
        }
        terminal.stdin.write(payload.getBytes(StandardCharsets.UTF_8));
        terminal.stdin.flush();
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        TerminalSession terminal = sessions.remove(session.getId());
        if (terminal != null) {
            try {
                terminal.stdin.close();
            } catch (Exception ignored) {
            }
            try {
                terminal.callback.close();
            } catch (Exception ignored) {
            }
            auditService.record("container", "terminal-close", terminal.containerId,
                    "session=" + session.getId(), "SUCCESS", null, 0);
        }
    }

    private String containerId(WebSocketSession session) {
        String path = session.getUri() == null ? "" : session.getUri().getPath();
        String prefix = "/ws/containers/";
        String id = path.startsWith(prefix) ? path.substring(prefix.length()) : "";
        int slash = id.indexOf('/');
        return slash > 0 ? id.substring(0, slash) : id;
    }

    private record TerminalSession(String containerId, String execId,
                                   PipedOutputStream stdin,
                                   ResultCallback.Adapter<Frame> callback) {
    }
}
