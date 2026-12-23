package com.audionovelashero.api.auth.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.audionovelashero.api.auth.config.RateLimitProperties;
import com.audionovelashero.api.auth.config.RateLimitProxyProperties;
import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class AuthRateLimitFilterTest {

    private AuthRateLimitService authRateLimitService;
    private RateLimitProperties rateLimitProperties;
    private ProblemResponseWriter problemResponseWriter;
    private JsonMapper jsonMapper;
    private FilterChain filterChain;

    @BeforeEach
    void setUp() {
        authRateLimitService = mock(AuthRateLimitService.class);
        rateLimitProperties = new RateLimitProperties(true, 10, 60L);
        jsonMapper = JsonMapper.builder()
                .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
                .build();
        problemResponseWriter = new ProblemResponseWriter(jsonMapper);
        filterChain = mock(FilterChain.class);
    }

    @Test
    void ignoresXForwardedForWhenTrustForwardedHeadersIsFalse() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                authRateLimitService,
                rateLimitProperties,
                new RateLimitProxyProperties(false),
                problemResponseWriter
        );

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr("10.0.0.5");
        request.addHeader("X-Forwarded-For", "203.0.113.9");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(authRateLimitService.check("10.0.0.5"))
                .thenReturn(new RateLimitDecision(true, 1L, 60L));

        filter.doFilter(request, response, filterChain);

        verify(authRateLimitService).check("10.0.0.5");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void usesFirstXForwardedForIpWhenTrustForwardedHeadersIsTrue() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                authRateLimitService,
                rateLimitProperties,
                new RateLimitProxyProperties(true),
                problemResponseWriter
        );

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr("10.0.0.5");
        request.addHeader("X-Forwarded-For", "203.0.113.9, 10.0.0.1");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(authRateLimitService.check("203.0.113.9"))
                .thenReturn(new RateLimitDecision(true, 1L, 60L));

        filter.doFilter(request, response, filterChain);

        verify(authRateLimitService).check("203.0.113.9");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void returns429WithRetryAfterAndProblemJsonWhenRateLimitExceeded() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(
                authRateLimitService,
                rateLimitProperties,
                new RateLimitProxyProperties(false),
                problemResponseWriter
        );

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/auth/register");
        request.setRemoteAddr("192.0.2.15");
        MockHttpServletResponse response = new MockHttpServletResponse();

        when(authRateLimitService.check("192.0.2.15"))
                .thenReturn(new RateLimitDecision(false, 11L, 42L));

        filter.doFilter(request, response, filterChain);

        verify(filterChain, never()).doFilter(request, response);
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader(HttpHeaders.RETRY_AFTER)).isEqualTo("42");
        assertThat(response.getContentType()).startsWith(MediaType.APPLICATION_PROBLEM_JSON_VALUE);

        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.get("status").asInt()).isEqualTo(429);
        assertThat(body.get("type").asString())
                .isEqualTo("https://audionovelas.hero/problems/rate-limit-exceeded");
        assertThat(body.get("retryAfterSeconds").asLong()).isEqualTo(42L);
    }
}
