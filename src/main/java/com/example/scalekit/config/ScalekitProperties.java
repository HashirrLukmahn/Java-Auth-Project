package com.example.scalekit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.NotBlank;

/**
 * Configuration properties for Scalekit authentication.
 * Values are loaded from application.yml or environment variables.
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "scalekit")
@Validated
public class ScalekitProperties {

    /**
     * Scalekit environment URL (e.g., https://your-env.scalekit.com)
     */
    @NotBlank(message = "Scalekit environment URL is required")
    private String environmentUrl;

    /**
     * Scalekit OAuth client ID
     */
    @NotBlank(message = "Scalekit client ID is required")
    private String clientId;

    /**
     * Scalekit OAuth client secret
     */
    @NotBlank(message = "Scalekit client secret is required")
    private String clientSecret;

    /**
     * OAuth callback redirect URI
     */
    @NotBlank(message = "Scalekit redirect URI is required")
    private String redirectUri;
}
