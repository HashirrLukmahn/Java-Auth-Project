package com.example.scalekit.config;

import com.example.scalekit.interceptor.AuthenticationInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC configuration for CORS and interceptors.
 */
@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AppSecurityProperties securityProperties;
    private final AuthenticationInterceptor authenticationInterceptor;

    /**
     * Configure CORS settings for cross-origin requests.
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        AppSecurityProperties.CorsConfig cors = securityProperties.getCors();

        registry.addMapping("/**")
                .allowedOrigins(cors.getAllowedOrigins().toArray(new String[0]))
                .allowedMethods(cors.getAllowedMethods().toArray(new String[0]))
                .allowedHeaders(cors.getAllowedHeaders().toArray(new String[0]))
                .allowCredentials(cors.getAllowCredentials())
                .maxAge(cors.getMaxAge());
    }

    /**
     * Register the authentication interceptor for protected routes.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authenticationInterceptor)
                .addPathPatterns("/api/**") // Apply to all API routes
                .excludePathPatterns(
                        "/auth/**",         // Exclude auth endpoints
                        "/public/**",       // Exclude public endpoints
                        "/error",           // Exclude error endpoint
                        "/h2-console/**"    // Exclude H2 console in dev
                );
    }
}
