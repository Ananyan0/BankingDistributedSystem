package com.banking.exchangeservice.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
@Slf4j
public class GatewaySecurityFilter extends OncePerRequestFilter {

    private static final String HEADER_USER_ID   = "X-User-Id";
    private static final String HEADER_USER_ROLE = "X-User-Role";
    private static final String HEADER_USERNAME  = "X-Username";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        try {
            String xUserId   = request.getHeader(HEADER_USER_ID);
            String xUserRole = request.getHeader(HEADER_USER_ROLE);
            String xUsername = request.getHeader(HEADER_USERNAME);

            if (isBlank(xUserId) || isBlank(xUserRole) || isBlank(xUsername)) {
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            UUID userId;
            try {
                userId = UUID.fromString(xUserId);
            } catch (IllegalArgumentException e) {
                log.warn("GatewaySecurityFilter: X-User-Id header is not a valid UUID");
                SecurityContextHolder.clearContext();
                filterChain.doFilter(request, response);
                return;
            }

            var authority = new SimpleGrantedAuthority("ROLE_" + xUserRole);
            var auth = new UsernamePasswordAuthenticationToken(
                    xUsername, null, List.of(authority));
            auth.setDetails(userId);

            var context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);

        } catch (Exception e) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
