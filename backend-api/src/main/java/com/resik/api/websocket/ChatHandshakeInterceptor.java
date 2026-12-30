package com.resik.api.websocket;

import com.resik.api.entity.User;
import com.resik.api.security.TokenAuthService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;
import java.util.Optional;

/** Identitas sesi chat hanya berasal dari JWT di header Authorization, bukan dari parameter URL. */
@Component
public class ChatHandshakeInterceptor implements HandshakeInterceptor {

    static final String ATTR_USER_ID = "userId";
    static final String ATTR_STAF = "staf";

    private final TokenAuthService tokenAuth;

    public ChatHandshakeInterceptor(TokenAuthService tokenAuth) {
        this.tokenAuth = tokenAuth;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler handler, Map<String, Object> attributes) {
        Optional<User> user = tokenAuth.autentikasi(request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                .filter(u -> !u.isWajibGantiPassword());
        if (user.isEmpty()) {
            response.setStatusCode(HttpStatus.UNAUTHORIZED);
            return false;
        }
        attributes.put(ATTR_USER_ID, user.get().getId());
        attributes.put(ATTR_STAF, !"MASYARAKAT".equals(user.get().getRole()));
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler handler, Exception exception) { }
}
