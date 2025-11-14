package com.example.scalekit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * Application security configuration properties.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "app.security")
@Validated
public class AppSecurityProperties {

    /**
     * Secret key for encrypting tokens (must be 32+ characters)
     */
    @NotBlank(message = "Encryption key is required")
    private String encryptionKey;

    /**
     * Cookie configuration
     */
    @NotNull
    private CookieConfig cookie = new CookieConfig();

    /**
     * CORS configuration
     */
    @NotNull
    private CorsConfig cors = new CorsConfig();

    @Data
    public static class CookieConfig {
        private String name = "scalekit_session";
        private Integer maxAge = 3600; // 1 hour
        private Boolean httpOnly = true;
        private Boolean secure = false; // Set to true in production
        private String sameSite = "Lax";
        private String path = "/";
    }

    @Data
    public static class CorsConfig {
        private List<String> allowedOrigins = List.of("http://localhost:3000");
        private List<String> allowedMethods = List.of("GET", "POST", "PUT", "DELETE", "OPTIONS");
        private List<String> allowedHeaders = List.of("*");
        private Boolean allowCredentials = true;
        private Long maxAge = 3600L;
    }
}
