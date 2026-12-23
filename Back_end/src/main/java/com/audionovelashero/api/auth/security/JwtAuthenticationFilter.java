package com.audionovelashero.api.auth.security;

import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final TokenDenylistService tokenDenylistService;
    private final ProblemResponseWriter problemResponseWriter;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            TokenDenylistService tokenDenylistService,
            ProblemResponseWriter problemResponseWriter
    ) {
        this.jwtService = jwtService;
        this.tokenDenylistService = tokenDenylistService;
        this.problemResponseWriter = problemResponseWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        if (HttpMethod.OPTIONS.matches(method)) {
            return true;
        }

        String path = resolvePath(request);
        if ("/actuator/health".equals(path) || "/actuator/info".equals(path)) {
            return true;
        }
        if (HttpMethod.GET.matches(method) && "/api/v1/health".equals(path)) {
            return true;
        }
        return HttpMethod.POST.matches(method)
                && ("/api/v1/auth/login".equals(path) || "/api/v1/auth/register".equals(path));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || authHeader.isBlank()) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!authHeader.startsWith(BEARER_PREFIX)) {
            SecurityContextHolder.clearContext();
            problemResponseWriter.write(
                    request,
                    response,
                    HttpStatus.UNAUTHORIZED,
                    "invalid-token",
                    "Token inválido",
                    "El encabezado Authorization debe utilizar el esquema Bearer."
            );
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();
        AuthenticatedUser principal;
        try {
            principal = jwtService.parseAndValidate(token);
        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            problemResponseWriter.write(
                    request,
                    response,
                    HttpStatus.UNAUTHORIZED,
                    "invalid-token",
                    "Token inválido",
                    "El token de autenticación es inválido o ha expirado."
            );
            return;
        }

        if (tokenDenylistService.isDenied(principal.jti())) {
            SecurityContextHolder.clearContext();
            problemResponseWriter.write(
                    request,
                    response,
                    HttpStatus.UNAUTHORIZED,
                    "token-revoked",
                    "Sesión revocada",
                    "La sesión ha sido cerrada o el token fue revocado."
            );
            return;
        }

        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + principal.role().name()));
        var authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }

    private String resolvePath(HttpServletRequest request) {
        String requestUri = request.getRequestURI();
        if (requestUri == null) {
            return "";
        }
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && requestUri.startsWith(contextPath)) {
            return requestUri.substring(contextPath.length());
        }
        return requestUri;
    }
}
