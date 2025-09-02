package com.mercure.config;

import com.mercure.service.UserService;
import com.mercure.utils.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.util.StringUtils;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.servlet.http.HttpSession;
import java.util.Map;

@Configuration
public class HandShakeInterceptor implements HandshakeInterceptor {

    @Autowired
    private UserService userService;

    @Autowired
    private JwtUtil jwtUtil;

    private Logger log = LoggerFactory.getLogger(HandShakeInterceptor.class);

    // List of allowed origins for CORS
    private static final String[] ALLOWED_ORIGINS = {
            "http://localhost:3000",
            "http://localhost:5173",
            "http://127.0.0.1:3000",
            "http://127.0.0.1:5173"
    };

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {

        log.info("WebSocket handshake initiated from origin: {}", request.getHeaders().getOrigin());

        // Check origin (basic CORS validation)
        String origin = request.getHeaders().getOrigin();
        if (origin != null && !isOriginAllowed(origin)) {
            log.warn("Origin not allowed: {}", origin);
            return false;
        }

        try {
            // Extract token from query parameters or headers
            String token = extractTokenFromRequest(request);

            if (StringUtils.isEmpty(token)) {
                log.warn("No token found in WebSocket handshake");
                return false;
            }

            // Validate token and get username
            String username = jwtUtil.getUserNameFromJwtToken(token);
            if (StringUtils.isEmpty(username)) {
                log.warn("Invalid token in WebSocket handshake");
                return false;
            }

            // Get user from database
            Integer userId = userService.findUserIdWithToken(token);
            if (userId == null || userId == 0) {
                log.warn("User not found for token: {}", token);
                return false;
            }

            // Store user information in attributes
            attributes.put("userId", userId);
            attributes.put("username", username);
            attributes.put("token", token);

            // Store session in user service
            if (request instanceof ServletServerHttpRequest) {
                ServletServerHttpRequest servletRequest = (ServletServerHttpRequest) request;
                HttpSession session = servletRequest.getServletRequest().getSession();
                attributes.put("sessionId", session.getId());
                userService.getWsSessions().put(userId, session.getId());
            }

            log.info("WebSocket handshake successful for user: {} (ID: {})", username, userId);
            return true;

        } catch (Exception e) {
            log.error("Error during WebSocket handshake: {}", e.getMessage(), e);
            return false;
        }
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        if (exception != null) {
            log.error("WebSocket handshake failed: {}", exception.getMessage(), exception);
        } else {
            // Set CORS headers for the response
            String origin = request.getHeaders().getOrigin();
            if (origin != null && isOriginAllowed(origin)) {
                response.getHeaders().add("Access-Control-Allow-Origin", origin);
                response.getHeaders().add("Access-Control-Allow-Credentials", "true");
            }
            log.info("WebSocket handshake completed successfully");
        }
    }

    private String extractTokenFromRequest(ServerHttpRequest request) {
        // Try to get token from query parameters
        String query = request.getURI().getQuery();
        if (query != null && query.contains("token=")) {
            String[] params = query.split("&");
            for (String param : params) {
                if (param.startsWith("token=")) {
                    return param.substring(6); // Remove "token=" prefix
                }
            }
        }

        // Try to get token from headers (for non-SockJS clients)
        if (request.getHeaders().containsKey("Authorization")) {
            String authHeader = request.getHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                return authHeader.substring(7);
            }
        }

        return null;
    }

    private boolean isOriginAllowed(String origin) {
        for (String allowedOrigin : ALLOWED_ORIGINS) {
            if (allowedOrigin.equals(origin)) {
                return true;
            }
        }
        return false;
    }
}