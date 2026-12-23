package com.audionovelashero.api.auth.config;

import com.audionovelashero.api.auth.security.AuthRateLimitFilter;
import com.audionovelashero.api.auth.security.AuthRateLimitService;
import com.audionovelashero.api.common.exception.ProblemResponseWriter;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({RateLimitProperties.class, RateLimitProxyProperties.class})
public class AuthRateLimitConfig {

    @Bean
    public AuthRateLimitFilter authRateLimitFilter(
            AuthRateLimitService authRateLimitService,
            RateLimitProperties rateLimitProperties,
            RateLimitProxyProperties rateLimitProxyProperties,
            ProblemResponseWriter problemResponseWriter
    ) {
        return new AuthRateLimitFilter(
                authRateLimitService,
                rateLimitProperties,
                rateLimitProxyProperties,
                problemResponseWriter
        );
    }

    @Bean
    public FilterRegistrationBean<AuthRateLimitFilter> authRateLimitFilterRegistration(
            AuthRateLimitFilter filter
    ) {
        FilterRegistrationBean<AuthRateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
