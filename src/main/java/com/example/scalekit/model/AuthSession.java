package com.example.scalekit.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Represents an authenticated user session.
 *
 * This object contains the tokens and user profile information
 * for an authenticated session. It is encrypted and stored in a secure cookie.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthSession {

    /**
     * OAuth access token for API requests
     */
    private String accessToken;

    /**
     * Refresh token for obtaining new access tokens
     */
    private String refreshToken;

    /**
     * ID token containing user identity claims
     */
    private String idToken;

    /**
     * Token expiration time (Unix timestamp in seconds)
     */
    private Long expiresAt;

    /**
     * User profile information
     */
    private UserProfile userProfile;

    /**
     * Checks if the access token has expired
     */
    public boolean isExpired() {
        if (expiresAt == null) {
            return true;
        }
        long currentTime = System.currentTimeMillis() / 1000;
        // Add 5 minute buffer for token refresh
        return currentTime >= (expiresAt - 300);
    }
}
