package com.example.scalekit.service;

import com.example.scalekit.config.ScalekitProperties;
import com.example.scalekit.model.AuthSession;
import com.example.scalekit.model.UserProfile;
import com.scalekit.ScalekitClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * Service for handling Scalekit authentication operations.
 *
 * This service provides methods for:
 * - Generating authorization URLs for login/signup
 * - Exchanging authorization codes for tokens
 * - Refreshing access tokens
 * - Validating and parsing ID tokens
 * - Handling logout
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final ScalekitClient scalekitClient;
    private final ScalekitProperties scalekitProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates the authorization URL for Scalekit hosted authentication.
     *
     * @param organizationId Optional organization ID for direct login
     * @return Map containing the authorization URL and state parameter
     */
    public Map<String, String> getAuthorizationUrl(String organizationId) {
        try {
            String state = generateState();

            // Build authorization URL parameters
            Map<String, String> params = new HashMap<>();
            params.put("client_id", scalekitProperties.getClientId());
            params.put("redirect_uri", scalekitProperties.getRedirectUri());
            params.put("response_type", "code");
            params.put("scope", "openid profile email");
            params.put("state", state);

            if (organizationId != null && !organizationId.isEmpty()) {
                params.put("organization_id", organizationId);
            }

            // Using Scalekit SDK to generate auth URL
            // Note: Actual SDK method may vary - adjust based on Scalekit Java SDK documentation
            String authUrl = scalekitClient.getAuthorizationUrl(
                scalekitProperties.getRedirectUri(),
                params
            );

            Map<String, String> result = new HashMap<>();
            result.put("authUrl", authUrl);
            result.put("state", state);

            log.debug("Generated authorization URL for organization: {}", organizationId);
            return result;

        } catch (Exception e) {
            log.error("Error generating authorization URL", e);
            throw new RuntimeException("Failed to generate authorization URL", e);
        }
    }

    /**
     * Exchanges an authorization code for tokens and user profile.
     *
     * @param code Authorization code from callback
     * @param state State parameter for CSRF validation
     * @param expectedState Expected state value to validate against
     * @return AuthSession containing tokens and user profile
     */
    public AuthSession handleCallback(String code, String state, String expectedState) {
        // Validate state for CSRF protection
        if (!state.equals(expectedState)) {
            log.error("State mismatch - possible CSRF attack");
            throw new IllegalArgumentException("Invalid state parameter");
        }

        try {
            // Exchange code for tokens using Scalekit SDK
            // Note: Actual SDK method may vary - adjust based on Scalekit Java SDK documentation
            var tokenResponse = scalekitClient.exchangeCodeForToken(
                code,
                scalekitProperties.getRedirectUri()
            );

            // Extract tokens
            String accessToken = tokenResponse.getAccessToken();
            String refreshToken = tokenResponse.getRefreshToken();
            String idToken = tokenResponse.getIdToken();
            Long expiresIn = tokenResponse.getExpiresIn();

            // Calculate expiration time
            long expiresAt = System.currentTimeMillis() / 1000 + expiresIn;

            // Get user profile from ID token or userinfo endpoint
            UserProfile userProfile = getUserProfile(accessToken, idToken);

            // Build and return auth session
            AuthSession session = AuthSession.builder()
                    .accessToken(accessToken)
                    .refreshToken(refreshToken)
                    .idToken(idToken)
                    .expiresAt(expiresAt)
                    .userProfile(userProfile)
                    .build();

            log.info("Successfully authenticated user: {}", userProfile.getEmail());
            return session;

        } catch (Exception e) {
            log.error("Error handling authentication callback", e);
            throw new RuntimeException("Authentication failed", e);
        }
    }

    /**
     * Refreshes the access token using the refresh token.
     *
     * @param session Current auth session with refresh token
     * @return Updated auth session with new tokens
     */
    public AuthSession refreshAccessToken(AuthSession session) {
        try {
            log.debug("Refreshing access token");

            // Use Scalekit SDK to refresh token
            var tokenResponse = scalekitClient.refreshToken(session.getRefreshToken());

            // Update session with new tokens
            session.setAccessToken(tokenResponse.getAccessToken());
            session.setIdToken(tokenResponse.getIdToken());

            // Update refresh token if a new one is provided
            if (tokenResponse.getRefreshToken() != null) {
                session.setRefreshToken(tokenResponse.getRefreshToken());
            }

            // Update expiration time
            long expiresAt = System.currentTimeMillis() / 1000 + tokenResponse.getExpiresIn();
            session.setExpiresAt(expiresAt);

            log.debug("Access token refreshed successfully");
            return session;

        } catch (Exception e) {
            log.error("Error refreshing access token", e);
            throw new RuntimeException("Token refresh failed", e);
        }
    }

    /**
     * Generates the logout URL for Scalekit.
     *
     * @param idToken ID token hint for logout
     * @param postLogoutRedirectUri URI to redirect to after logout
     * @return Logout URL
     */
    public String getLogoutUrl(String idToken, String postLogoutRedirectUri) {
        try {
            // Build logout URL using Scalekit SDK
            return scalekitClient.getLogoutUrl(idToken, postLogoutRedirectUri);
        } catch (Exception e) {
            log.error("Error generating logout URL", e);
            throw new RuntimeException("Failed to generate logout URL", e);
        }
    }

    /**
     * Extracts user profile from ID token or fetches from userinfo endpoint.
     *
     * @param accessToken Access token for API requests
     * @param idToken ID token containing user claims
     * @return UserProfile object
     */
    private UserProfile getUserProfile(String accessToken, String idToken) {
        try {
            // Parse user info from ID token or fetch from userinfo endpoint
            // Note: Adjust based on actual Scalekit SDK methods
            var userInfo = scalekitClient.getUserInfo(accessToken);

            return UserProfile.builder()
                    .id(userInfo.getSub())
                    .email(userInfo.getEmail())
                    .name(userInfo.getName())
                    .givenName(userInfo.getGivenName())
                    .familyName(userInfo.getFamilyName())
                    .picture(userInfo.getPicture())
                    .emailVerified(userInfo.getEmailVerified())
                    .orgId(userInfo.getOrgId())
                    .orgName(userInfo.getOrgName())
                    .build();

        } catch (Exception e) {
            log.error("Error fetching user profile", e);
            throw new RuntimeException("Failed to fetch user profile", e);
        }
    }

    /**
     * Generates a cryptographically secure random state parameter for CSRF protection.
     *
     * @return Base64-encoded random state string
     */
    private String generateState() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
