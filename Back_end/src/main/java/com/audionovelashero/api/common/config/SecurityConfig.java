package com.audionovelashero.api.common.config;

import com.audionovelashero.api.auth.security.AuthRateLimitFilter;
import com.audionovelashero.api.auth.security.JwtAuthenticationFilter;
import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import tools.jackson.databind.json.JsonMapper;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public ProblemResponseWriter problemResponseWriter(JsonMapper jsonMapper) {
        return new ProblemResponseWriter(jsonMapper);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Qualifier("corsConfigurationSource") CorsConfigurationSource corsConfigurationSource,
            ProblemResponseWriter problemResponseWriter,
            ObjectProvider<AuthRateLimitFilter> authRateLimitFilterProvider,
            ObjectProvider<JwtAuthenticationFilter> jwtAuthenticationFilterProvider
    ) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/health").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        .requestMatchers("/api/v1/media/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/works/featured", "/api/v1/works", "/api/v1/works/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/works").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/works/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/works/*/chapters").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/works/*/chapters/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/works/*/chapters/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/chapters/*/stream").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/authors/followed").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/authors/*/follow").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/v1/authors/*/follow").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/authors").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/authors").hasRole("ADMIN")
                        .requestMatchers("/api/v1/playback/**").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/v1/moderation/reports").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/v1/moderation/reports").hasAnyRole("ADMIN", "MODERATOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/moderation/reports/*").hasAnyRole("ADMIN", "MODERATOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/moderation/works/*").hasAnyRole("ADMIN", "MODERATOR")
                        .anyRequest().authenticated()
                )
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(problemAuthenticationEntryPoint(problemResponseWriter))
                        .accessDeniedHandler(problemAccessDeniedHandler(problemResponseWriter))
                );

        AuthRateLimitFilter authRateLimitFilter = authRateLimitFilterProvider.getIfAvailable();
        if (authRateLimitFilter != null) {
            http.addFilterBefore(authRateLimitFilter, UsernamePasswordAuthenticationFilter.class);
        }

        JwtAuthenticationFilter jwtAuthenticationFilter = jwtAuthenticationFilterProvider.getIfAvailable();
        if (jwtAuthenticationFilter != null) {
            http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        }

        return http.build();
    }

    private AuthenticationEntryPoint problemAuthenticationEntryPoint(
            ProblemResponseWriter problemResponseWriter
    ) {
        return (request, response, authException) -> problemResponseWriter.write(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                "unauthorized",
                "No autenticado",
                "Se requiere autenticación para acceder a este recurso."
        );
    }

    private AccessDeniedHandler problemAccessDeniedHandler(
            ProblemResponseWriter problemResponseWriter
    ) {
        return (request, response, accessDeniedException) -> problemResponseWriter.write(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "access-denied",
                "Acceso denegado",
                "No tienes permisos para realizar esta acción."
        );
    }
}
