package com.dockerpilot.terminal;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.dockerpilot.security.JwtTokenProvider;
import com.dockerpilot.system.entity.Admin;
import com.dockerpilot.system.mapper.AdminMapper;
import io.jsonwebtoken.Claims;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

@Component
public class TerminalAuthInterceptor implements HandshakeInterceptor {

    private final JwtTokenProvider tokenProvider;
    private final AdminMapper adminMapper;

    public TerminalAuthInterceptor(JwtTokenProvider tokenProvider, AdminMapper adminMapper) {
        this.tokenProvider = tokenProvider;
        this.adminMapper = adminMapper;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = UriComponentsBuilder.fromUri(request.getURI()).build()
                .getQueryParams().getFirst("token");
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = tokenProvider.parse(token);
            Admin admin = adminMapper.selectOne(new LambdaQueryWrapper<Admin>()
                    .eq(Admin::getUsername, claims.getSubject()));
            String pwdAt = claims.get("pwdAt", String.class);
            if (admin == null || !admin.getUpdatedAt().equals(pwdAt)) {
                return false;
            }
            attributes.put("username", admin.getUsername());
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
    }
}
