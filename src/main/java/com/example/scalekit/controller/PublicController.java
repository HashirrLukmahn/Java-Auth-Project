package com.example.scalekit.controller;

import com.example.scalekit.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Public endpoints that don't require authentication.
 */
@RestController
@RequestMapping("/public")
public class PublicController {

    /**
     * Health check endpoint.
     *
     * @return Application health status
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, String>>> health() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of(
                        "status", "UP",
                        "application", "Scalekit Auth Demo",
                        "version", "1.0.0"
                )
        ));
    }

    /**
     * Information about the authentication system.
     *
     * @return Authentication info
     */
    @GetMapping("/info")
    public ResponseEntity<ApiResponse<Map<String, Object>>> info() {
        return ResponseEntity.ok(ApiResponse.success(
                Map.of(
                        "authProvider", "Scalekit",
                        "authType", "Full Stack Authentication",
                        "features", Map.of(
                                "sso", true,
                                "mfa", true,
                                "organizationSupport", true,
                                "tokenRefresh", true
                        ),
                        "endpoints", Map.of(
                                "login", "/auth/login",
                                "callback", "/auth/callback",
                                "logout", "/auth/logout",
                                "session", "/auth/session"
                        )
                )
        ));
    }
}
