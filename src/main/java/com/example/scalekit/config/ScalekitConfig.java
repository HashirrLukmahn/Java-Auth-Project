package com.example.scalekit.config;

import com.scalekit.ScalekitClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration class for initializing the Scalekit client.
 *
 * This creates a singleton ScalekitClient bean that will be used
 * throughout the application for authentication operations.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class ScalekitConfig {

    private final ScalekitProperties scalekitProperties;

    /**
     * Creates and configures the Scalekit client bean.
     *
     * @return Configured ScalekitClient instance
     */
    @Bean
    public ScalekitClient scalekitClient() {
        log.info("Initializing Scalekit client with environment URL: {}",
                scalekitProperties.getEnvironmentUrl());

        return new ScalekitClient(
                scalekitProperties.getEnvironmentUrl(),
                scalekitProperties.getClientId(),
                scalekitProperties.getClientSecret()
        );
    }
}
