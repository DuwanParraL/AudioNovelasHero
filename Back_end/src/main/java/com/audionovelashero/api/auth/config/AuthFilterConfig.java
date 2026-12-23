package com.audionovelashero.api.auth.config;

import com.audionovelashero.api.auth.security.JwtAuthenticationFilter;
import com.audionovelashero.api.auth.security.JwtService;
import com.audionovelashero.api.auth.security.TokenDenylistService;
import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AuthFilterConfig {

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
            JwtService jwtService,
            TokenDenylistService tokenDenylistService,
            ProblemResponseWriter problemResponseWriter
    ) {
        return new JwtAuthenticationFilter(jwtService, tokenDenylistService, problemResponseWriter);
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtAuthenticationFilterRegistration(
            JwtAuthenticationFilter filter
    ) {
        FilterRegistrationBean<JwtAuthenticationFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
