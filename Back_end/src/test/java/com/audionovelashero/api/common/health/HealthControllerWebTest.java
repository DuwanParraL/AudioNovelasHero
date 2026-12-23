package com.audionovelashero.api.common.health;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.common.config.CorsConfig;
import com.audionovelashero.api.common.config.SecurityConfig;
import com.audionovelashero.api.common.exception.GlobalExceptionHandler;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@Import({SecurityConfig.class, CorsConfig.class, GlobalExceptionHandler.class})
class HealthControllerWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @Test
    void healthReturnsOkWhenPostgresAndRedisAreUp() throws Exception {
        when(healthService.checkHealth()).thenReturn(new HealthResponse(
                HealthService.STATUS_UP,
                Instant.parse("2026-12-23T19:00:00Z"),
                Map.of("postgres", HealthService.STATUS_UP, "redis", HealthService.STATUS_UP)
        ));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components.postgres").value("UP"))
                .andExpect(jsonPath("$.components.redis").value("UP"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void healthReturnsServiceUnavailableWhenRedisIsDown() throws Exception {
        when(healthService.checkHealth()).thenReturn(new HealthResponse(
                HealthService.STATUS_DOWN,
                Instant.parse("2026-12-23T19:00:00Z"),
                Map.of("postgres", HealthService.STATUS_UP, "redis", HealthService.STATUS_DOWN)
        ));

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value("DOWN"))
                .andExpect(jsonPath("$.components.postgres").value("UP"))
                .andExpect(jsonPath("$.components.redis").value("DOWN"));
    }

    @Test
    void corsPreflightAllowsConfiguredOriginWithCredentials() throws Exception {
        mockMvc.perform(options("/api/v1/health")
                        .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:3000"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void unauthenticatedRequestToPrivateEndpointReturnsProblemDetailUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/private-check"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
