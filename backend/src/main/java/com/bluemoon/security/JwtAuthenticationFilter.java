package com.bluemoon.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import com.bluemoon.user.entity.UserStatus;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.user.repository.UserRoleRepository;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;

    public JwtAuthenticationFilter(
            JwtTokenProvider jwtTokenProvider,
            TokenBlacklistService tokenBlacklistService,
            UserRepository userRepository,
            UserRoleRepository userRoleRepository
    ) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
        this.userRepository = userRepository;
        this.userRoleRepository = userRoleRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length());
            if (jwtTokenProvider.validateToken(token)
                    && !tokenBlacklistService.isRevoked(jwtTokenProvider.extractJti(token))
                    && SecurityContextHolder.getContext().getAuthentication() == null) {
                String subject = jwtTokenProvider.extractSubject(token);
                var user = userRepository.findByEmailIgnoreCase(subject);
                if (user.isEmpty() || user.get().getStatus() != UserStatus.ACTIVE
                        || !user.get().getUserId().equals(jwtTokenProvider.extractUserId(token))) {
                    filterChain.doFilter(request, response);
                    return;
                }
                List<String> currentRoles = userRoleRepository.findByIdUserId(user.get().getUserId())
                        .stream().map(role -> role.getRole().getRoleCode()).toList();
                List<String> tokenRoles = jwtTokenProvider.extractRoles(token);
                if (!currentRoles.containsAll(tokenRoles)) {
                    filterChain.doFilter(request, response);
                    return;
                }
                List<SimpleGrantedAuthority> authorities = tokenRoles
                        .stream()
                        .map(role -> role.startsWith("ROLE_") ? role : "ROLE_" + role)
                        .map(SimpleGrantedAuthority::new)
                        .toList();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(subject, null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        filterChain.doFilter(request, response);
    }
}
