package com.dockerpilot.terminal;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class TerminalWebSocketConfig implements WebSocketConfigurer {

    private final TerminalWebSocketHandler handler;
    private final TerminalAuthInterceptor authInterceptor;

    public TerminalWebSocketConfig(TerminalWebSocketHandler handler,
                                   TerminalAuthInterceptor authInterceptor) {
        this.handler = handler;
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/ws/containers/{containerId}/terminal")
                .addInterceptors(authInterceptor)
                .setAllowedOriginPatterns("*");
    }
}
