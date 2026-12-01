package com.iams.config;

import com.iams.security.ForcePasswordChangeInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final ForcePasswordChangeInterceptor forcePasswordChange;

    public WebConfig(ForcePasswordChangeInterceptor forcePasswordChange) {
        this.forcePasswordChange = forcePasswordChange;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(forcePasswordChange)
                .excludePathPatterns("/css/**", "/js/**", "/login", "/logout", "/error");
    }
}
