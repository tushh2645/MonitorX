package com.monitorx.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.context.annotation.Profile;


import com.monitorx.backend.security.LoginRateLimitInterceptor;

@Configuration
@Profile("!test")
public class LoginRateLimitConfig implements WebMvcConfigurer {

    private final LoginRateLimitInterceptor loginRateLimitInterceptor;

    public LoginRateLimitConfig(
            LoginRateLimitInterceptor loginRateLimitInterceptor) {
        this.loginRateLimitInterceptor = loginRateLimitInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(loginRateLimitInterceptor)
        .addPathPatterns(
        	    "/api/auth/login",
        	    "/api/auth/register"
        	);
    }
    
    
}