package com.example.scalekit.controller;

import com.example.scalekit.dto.ApiResponse;
import com.example.scalekit.interceptor.AuthenticationInterceptor;
import com.example.scalekit.model.AuthSession;
import com.example.scalekit.model.UserProfile;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

/**
 * Sample protected API endpoints demonstrating authentication.
 *
 * These endpoints are protected by the AuthenticationInterceptor
 * which validates the session cookie and automatically refreshes tokens.
 *
 * All endpoints under /api/** require authentication.
 */
@Slf4j
@RestController
@RequestMapping("/api")
public class ApiController {

    /**
     * Get current user profile.
     * Demonstrates accessing authenticated user information.
     *
     * @param request HTTP request
     * @return Current user profile
     */
    @GetMapping("/profile")
    public ResponseEntity<ApiResponse<UserProfile>> getProfile(HttpServletRequest request) {
        AuthSession session = getAuthenticatedSession(request);
        UserProfile profile = session.getUserProfile();

        log.info("Profile requested by user: {}", profile.getEmail());

        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    /**
     * Get user dashboard data.
     * Example of a protected endpoint returning user-specific data.
     *
     * @param request HTTP request
     * @return Dashboard data
     */
    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboard(HttpServletRequest request) {
        AuthSession session = getAuthenticatedSession(request);
        UserProfile profile = session.getUserProfile();

        Map<String, Object> dashboardData = Map.of(
                "user", profile,
                "organization", Map.of(
                        "id", profile.getOrgId() != null ? profile.getOrgId() : "none",
                        "name", profile.getOrgName() != null ? profile.getOrgName() : "Personal"
                ),
                "stats", Map.of(
                        "loginCount", 1,
                        "lastLogin", Instant.now().toString()
                ),
                "features", Map.of(
                        "sso", profile.getOrgId() != null,
                        "multiOrg", false
                )
        );

        return ResponseEntity.ok(ApiResponse.success("Dashboard data retrieved", dashboardData));
    }

    /**
     * Update user preferences.
     * Example of a protected POST endpoint.
     *
     * @param preferences User preferences to update
     * @param request HTTP request
     * @return Success response
     */
    @PostMapping("/preferences")
    public ResponseEntity<ApiResponse<Map<String, Object>>> updatePreferences(
            @RequestBody Map<String, Object> preferences,
            HttpServletRequest request
    ) {
        AuthSession session = getAuthenticatedSession(request);
        UserProfile profile = session.getUserProfile();

        log.info("Preferences updated by user: {}", profile.getEmail());

        // In a real application, you would save these to a database
        Map<String, Object> result = Map.of(
                "message", "Preferences updated successfully",
                "preferences", preferences,
                "updatedBy", profile.getEmail()
        );

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    /**
     * Test endpoint to verify authentication is working.
     *
     * @param request HTTP request
     * @return Authentication test result
     */
    @GetMapping("/test-auth")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testAuth(HttpServletRequest request) {
        AuthSession session = getAuthenticatedSession(request);

        Map<String, Object> authInfo = Map.of(
                "authenticated", true,
                "userId", session.getUserProfile().getId(),
                "email", session.getUserProfile().getEmail(),
                "tokenExpiry", session.getExpiresAt(),
                "currentTime", System.currentTimeMillis() / 1000
        );

        return ResponseEntity.ok(ApiResponse.success("Authentication verified", authInfo));
    }

    /**
     * Helper method to retrieve the authenticated session from request attributes.
     * The session is set by the AuthenticationInterceptor.
     *
     * @param request HTTP request
     * @return Authenticated session
     */
    private AuthSession getAuthenticatedSession(HttpServletRequest request) {
        return (AuthSession) request.getAttribute(AuthenticationInterceptor.SESSION_ATTRIBUTE);
    }
}
