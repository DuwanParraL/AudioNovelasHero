package com.audionovelashero.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.audionovelashero.api.auth.domain.User;
import com.audionovelashero.api.auth.dto.AuthSessionResponse;
import com.audionovelashero.api.auth.dto.LoginRequest;
import com.audionovelashero.api.auth.dto.RegisterRequest;
import com.audionovelashero.api.auth.repository.UserRepository;
import com.audionovelashero.api.auth.security.AuthenticatedUser;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.auth.security.TokenDenylistService;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.storage.s3.auto-create-buckets=false",
        "app.auth.admin-seed.enabled=false",
        "app.rate-limit.trust-forwarded-headers=true",
        "app.rate-limit.auth.enabled=true",
        "app.rate-limit.auth.max-requests=5",
        "app.rate-limit.auth.window-seconds=60"
})
class AuthIntegrationTest {

    private static final String X_FORWARDED_FOR = "X-Forwarded-For";
    private static final String TEST_PASSWORD = "StrongPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private JwtService jwtService;

    private final List<String> createdUsernames = new ArrayList<>();
    private final List<String> createdDenylistKeys = new ArrayList<>();

    @AfterEach
    void cleanup() {
        for (String username : createdUsernames) {
            userRepository.findByUsernameIgnoreCase(username).ifPresent(userRepository::delete);
        }
        createdUsernames.clear();

        if (!createdDenylistKeys.isEmpty()) {
            stringRedisTemplate.delete(createdDenylistKeys);
            createdDenylistKeys.clear();
        }

        Set<String> rateLimitKeys = stringRedisTemplate.keys("ratelimit:auth:198.51.*");
        if (rateLimitKeys != null && !rateLimitKeys.isEmpty()) {
            stringRedisTemplate.delete(rateLimitKeys);
        }
    }

    @Test
    void registerWithEmailReturns201AndUserRole() throws Exception {
        String username = uniqueUsername("regmail");
        String email = username + "@example.test";
        RegisterRequest request = new RegisterRequest(username, "Usuario Correo", email, TEST_PASSWORD);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, "198.51.100.10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value(username))
                .andExpect(jsonPath("$.user.email").value(email))
                .andExpect(jsonPath("$.user.role").value("user"))
                .andExpect(jsonPath("$.user.ageVerified").value(false))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());
    }

    @Test
    void registerWithoutEmailReturns201WithNullEmail() throws Exception {
        String username = uniqueUsername("regnoem");
        RegisterRequest request = new RegisterRequest(username, "Usuario Sin Correo", null, TEST_PASSWORD);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, "198.51.100.11")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.username").value(username))
                .andExpect(jsonPath("$.user.email").isEmpty())
                .andExpect(jsonPath("$.user.role").value("user"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());

        User saved = userRepository.findByUsernameIgnoreCase(username).orElseThrow();
        assertThat(saved.getEmail()).isNull();
    }

    @Test
    void registerRejectsReservedAdminUsername() throws Exception {
        RegisterRequest request = new RegisterRequest("admin", "Fake Admin", null, TEST_PASSWORD);

        mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, "198.51.100.12")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void registerRejectsDuplicateUsernameAndDuplicateEmail() throws Exception {
        String username = uniqueUsername("dupuser");
        String email = username + "@example.test";
        registerUser(username, email, "198.51.100.13");

        RegisterRequest duplicateUsername = new RegisterRequest(username, "Dup User", null, TEST_PASSWORD);
        mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, "198.51.100.14")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(duplicateUsername)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        String otherUsername = uniqueUsername("dupmail");
        RegisterRequest duplicateEmail = new RegisterRequest(otherUsername, "Dup Email", email, TEST_PASSWORD);
        mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, "198.51.100.15")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(duplicateEmail)))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void loginAcceptsValidCredentialsAndRejectsInvalidPassword() throws Exception {
        String username = uniqueUsername("loginok");
        registerUser(username, null, "198.51.100.16");

        LoginRequest validRequest = new LoginRequest(username, TEST_PASSWORD);
        mockMvc.perform(post("/api/v1/auth/login")
                        .header(X_FORWARDED_FOR, "198.51.100.17")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(validRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.username").value(username))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty());

        LoginRequest invalidRequest = new LoginRequest(username, "WrongPassword999!");
        mockMvc.perform(post("/api/v1/auth/login")
                        .header(X_FORWARDED_FOR, "198.51.100.18")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void meAndVerifyAgePersistInPostgres() throws Exception {
        String username = uniqueUsername("agechk");
        AuthSessionResponse session = registerUser(username, null, "198.51.100.19");
        String authHeader = "Bearer " + session.token();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.ageVerified").value(false));

        mockMvc.perform(post("/api/v1/auth/verify-age")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ageVerified").value(true))
                .andExpect(jsonPath("$.ageVerifiedAt").isNotEmpty());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ageVerified").value(true))
                .andExpect(jsonPath("$.ageVerifiedAt").isNotEmpty());

        User persisted = userRepository.findByUsernameIgnoreCase(username).orElseThrow();
        assertThat(persisted.getAgeVerifiedAt()).isNotNull();
    }

    @Test
    void logoutRevokesJwtInRedisDenylist() throws Exception {
        String username = uniqueUsername("logoutu");
        AuthSessionResponse session = registerUser(username, null, "198.51.100.20");
        String authHeader = "Bearer " + session.token();
        AuthenticatedUser principal = jwtService.parseAndValidate(session.token());
        createdDenylistKeys.add(TokenDenylistService.KEY_PREFIX + principal.jti());

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, authHeader))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginRateLimitReturns429WithProblemDetailAndRetryAfter() throws Exception {
        String rateLimitIp = "198.51.100.99";
        LoginRequest request = new LoginRequest("nonexistent_rate_limit_user", "BadPassword123!");
        String body = jsonMapper.writeValueAsString(request);

        for (int attempt = 1; attempt <= 5; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .header(X_FORWARDED_FOR, rateLimitIp)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isUnauthorized());
        }

        MvcResult blockedResult = mockMvc.perform(post("/api/v1/auth/login")
                        .header(X_FORWARDED_FOR, rateLimitIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.title").isNotEmpty())
                .andExpect(jsonPath("$.detail").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.retryAfterSeconds").isNumber())
                .andReturn();

        String retryAfterHeader = blockedResult.getResponse().getHeader(HttpHeaders.RETRY_AFTER);
        assertThat(retryAfterHeader).isNotNull();
        assertThat(Integer.parseInt(retryAfterHeader)).isGreaterThanOrEqualTo(1);
    }

    private AuthSessionResponse registerUser(String username, String email, String ip) throws Exception {
        RegisterRequest request = new RegisterRequest(username, "Display " + username, email, TEST_PASSWORD);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .header(X_FORWARDED_FOR, ip)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        return jsonMapper.readValue(result.getResponse().getContentAsString(), AuthSessionResponse.class);
    }

    private String uniqueUsername(String prefix) {
        String shortId = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String username = prefix + "_" + shortId;
        createdUsernames.add(username);
        return username;
    }
}
