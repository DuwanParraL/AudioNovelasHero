package com.audionovelashero.api.auth.security;

import com.audionovelashero.api.auth.config.RateLimitProperties;
import com.audionovelashero.api.auth.config.RateLimitProxyProperties;
import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthRateLimitFilter.class);
    private static final String X_FORWARDED_FOR_HEADER = "X-Forwarded-For";
    private static final int MAX_CLIENT_IP_LENGTH = 64;
    private static final String UNKNOWN_CLIENT_IP = "unknown";

    private final AuthRateLimitService authRateLimitService;
    private final RateLimitProperties properties;
    private final RateLimitProxyProperties proxyProperties;
    private final ProblemResponseWriter problemResponseWriter;

    public AuthRateLimitFilter(
            AuthRateLimitService authRateLimitService,
            RateLimitProperties properties,
            RateLimitProxyProperties proxyProperties,
            ProblemResponseWriter problemResponseWriter
    ) {
        this.authRateLimitService = authRateLimitService;
        this.properties = properties;
        this.proxyProperties = proxyProperties;
        this.problemResponseWriter = problemResponseWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!properties.enabled()) {
            return true;
        }
        if (!HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        String path = resolvePath(request);
        return !("/api/v1/auth/login".equals(path) || "/api/v1/auth/register".equals(path));
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String clientIp = extractClientIp(request);

        RateLimitDecision decision;
        try {
            decision = authRateLimitService.check(clientIp);
        } catch (RuntimeException ex) {
            log.warn("Rate limiter unavailable for auth endpoint; allowing request to proceed (fail-open).", ex);
            filterChain.doFilter(request, response);
            return;
        }

        if (!decision.allowed()) {
            long retryAfter = Math.max(1L, decision.retryAfterSeconds());
            problemResponseWriter.write(
                    request,
                    response,
                    HttpStatus.TOO_MANY_REQUESTS,
                    "rate-limit-exceeded",
                    "Demasiadas solicitudes",
                    "Has superado el límite de intentos permitido. Inténtalo de nuevo más tarde.",
                    Map.of("retryAfterSeconds", retryAfter),
                    Map.of(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfter))
            );
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String extractClientIp(HttpServletRequest request) {
        if (proxyProperties.trustForwardedHeaders()) {
            String forwardedFor = request.getHeader(X_FORWARDED_FOR_HEADER);
            if (forwardedFor != null && !forwardedFor.isBlank()) {
                String[] candidates = forwardedFor.split(",");
                for (String candidate : candidates) {
                    String sanitized = sanitizeForKey(candidate);
                    if (!sanitized.isEmpty()) {
                        return sanitized;
                    }
                }
            }
        }

        String remoteAddr = sanitizeForKey(request.getRemoteAddr());
        return remoteAddr.isEmpty() ? UNKNOWN_CLIENT_IP : remoteAddr;
    }

    private String sanitizeForKey(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        String bounded = trimmed.length() > MAX_CLIENT_IP_LENGTH
                ? trimmed.substring(0, MAX_CLIENT_IP_LENGTH)
                : trimmed;
        StringBuilder sanitized = new StringBuilder(bounded.length());
        for (int i = 0; i < bounded.length(); i++) {
            char ch = bounded.charAt(i);
            if ((ch >= 'a' && ch <= 'z')
                    || (ch >= 'A' && ch <= 'Z')
                    || (ch >= '0' && ch <= '9')
                    || ch == '.' || ch == ':' || ch == '-' || ch == '_') {
                sanitized.append(ch);
            }
        }
        return sanitized.toString();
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
