/*package com.mercure.config;

import com.mercure.service.CustomUserDetailsService;
import com.mercure.utils.JwtUtil;
import com.mercure.utils.StaticVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.WebUtils;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtWebConfig extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtWebConfig.class);

    @Autowired
    private CustomUserDetailsService userDetailsService;

    @Autowired
    private JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String jwtToken = null;
        String username = null;

        logger.debug("JWT Filter processing request: {}", request.getRequestURI());

        // Try to get token from cookie first
        Cookie cookie = WebUtils.getCookie(request, StaticVariable.SECURE_COOKIE);
        if (cookie != null) {
            jwtToken = cookie.getValue();
            logger.debug("Found JWT token in cookie: {}", jwtToken != null ? "[REDACTED]" : "null");
        }

        // Fallback: try to get token from Authorization header
        if (jwtToken == null) {
            String authHeader = request.getHeader("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                jwtToken = authHeader.substring(7);
                logger.debug("Found JWT token in Authorization header: [REDACTED]");
            }
        }

        // Validate token format before parsing
        if (jwtToken != null) {
            if (!isValidJwtFormat(jwtToken)) {
                logger.warn("Invalid JWT token format. Token: {}", jwtToken);
                // Continue the filter chain without authentication
                filterChain.doFilter(request, response);
                return;
            }

            try {
                username = jwtUtil.getUserNameFromJwtToken(jwtToken);
                logger.debug("Extracted username from JWT: {}", username);
            } catch (Exception e) {
                logger.error("JWT Token parsing error: {}", e.getMessage());
                // Continue the filter chain without authentication
                filterChain.doFilter(request, response);
                return;
            }
        } else {
            logger.debug("No JWT token found in request");
        }

        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                if (jwtUtil.validateToken(jwtToken, userDetails)) {
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    logger.debug("Authenticated user: {}", username);
                }
            } catch (Exception ex) {
                logger.error("Cannot set user authentication: {}", ex.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }

    /**
     * Basic validation to check if the token has proper JWT format (3 parts separated by dots)

    private boolean isValidJwtFormat(String token) {
        if (token == null || token.trim().isEmpty()) {
            logger.warn("Token is null or empty");
            return false;
        }

        // Check if token has exactly 2 dots (3 parts)
        int dotCount = 0;
        for (char c : token.toCharArray()) {
            if (c == '.') {
                dotCount++;
            }
        }

        if (dotCount != 2) {
            logger.warn("JWT token must contain exactly 2 dots. Found: {}. Token: {}", dotCount, token);
            return false;
        }

        // Split the token to verify it has 3 parts
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            logger.warn("JWT token must have 3 parts. Found: {}. Token: {}", parts.length, token);
            return false;
        }

        // Check if parts are not empty
        for (String part : parts) {
            if (part.isEmpty()) {
                logger.warn("JWT token part is empty. Token: {}", token);
                return false;
            }
        }

        return true;
    }
}*/