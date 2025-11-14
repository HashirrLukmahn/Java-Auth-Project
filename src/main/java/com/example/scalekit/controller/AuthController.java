package com.example.scalekit.controller;

import com.example.scalekit.dto.ApiResponse;
import com.example.scalekit.dto.AuthUrlResponse;
import com.example.scalekit.model.AuthSession;
import com.example.scalekit.service.AuthenticationService;
import com.example.scalekit.service.CookieService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

import java.util.Map;

/**
 * Controller handling authentication endpoints.
 *
 * Endpoints:
 * - GET  /auth/login - Generates Scalekit authorization URL
 * - GET  /auth/callback - Handles OAuth callback and establishes session
 * - POST /auth/logout - Clears session and redirects to Scalekit logout
 * - GET  /auth/session - Returns current session info
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationService authenticationService;
    private final CookieService cookieService;

    /**
     * Initiates the authentication flow by generating the Scalekit authorization URL.
     *
     * @param organizationId Optional organization ID for direct login
     * @param request HTTP request
     * @param httpSession HTTP session for storing state
     * @return Authorization URL and state
     */
    @GetMapping("/login")
    public ResponseEntity<ApiResponse<AuthUrlResponse>> login(
            @RequestParam(required = false) String organizationId,
            HttpServletRequest request,
            HttpSession httpSession
    ) {
        try {
            log.info("Initiating login flow for organization: {}", organizationId);

            // Generate authorization URL with state parameter
            Map<String, String> authData = authenticationService.getAuthorizationUrl(organizationId);

            // Store state in session for CSRF validation
            httpSession.setAttribute("oauth_state", authData.get("state"));

            AuthUrlResponse response = AuthUrlResponse.builder()
                    .authUrl(authData.get("authUrl"))
                    .state(authData.get("state"))
                    .build();

            return ResponseEntity.ok(ApiResponse.success(response));

        } catch (Exception e) {
            log.error("Error initiating login", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to initiate login", e.getMessage()));
        }
    }

    /**
     * Handles the OAuth callback from Scalekit.
     * Exchanges authorization code for tokens, creates session, and sets secure cookie.
     *
     * @param code Authorization code from Scalekit
     * @param state State parameter for CSRF validation
     * @param error Optional error from Scalekit
     * @param errorDescription Optional error description
     * @param request HTTP request
     * @param response HTTP response
     * @param httpSession HTTP session
     * @return Redirect to frontend success page
     */
    @GetMapping("/callback")
    public RedirectView callback(
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String state,
            @RequestParam(required = false) String error,
            @RequestParam(required = false, name = "error_description") String errorDescription,
            HttpServletRequest request,
            HttpServletResponse response,
            HttpSession httpSession
    ) {
        try {
            // Check for errors from Scalekit
            if (error != null) {
                log.error("Authentication error: {} - {}", error, errorDescription);
                return new RedirectView("/login?error=" + error);
            }

            // Validate required parameters
            if (code == null || state == null) {
                log.error("Missing code or state parameter");
                return new RedirectView("/login?error=missing_parameters");
            }

            // Retrieve and validate state
            String expectedState = (String) httpSession.getAttribute("oauth_state");
            if (expectedState == null) {
                log.error("No state found in session");
                return new RedirectView("/login?error=invalid_state");
            }

            // Remove state from session (one-time use)
            httpSession.removeAttribute("oauth_state");

            // Exchange code for tokens and get user profile
            AuthSession authSession = authenticationService.handleCallback(code, state, expectedState);

            // Set encrypted session cookie
            cookieService.setSessionCookie(response, authSession);

            log.info("Authentication successful for user: {}", authSession.getUserProfile().getEmail());

            // Redirect to frontend dashboard or home page
            return new RedirectView("/?authenticated=true");

        } catch (IllegalArgumentException e) {
            log.error("Invalid callback parameters", e);
            return new RedirectView("/login?error=invalid_request");

        } catch (Exception e) {
            log.error("Error handling authentication callback", e);
            return new RedirectView("/login?error=authentication_failed");
        }
    }

    /**
     * Returns the current authenticated session information.
     *
     * @param request HTTP request
     * @return Current user profile and session info
     */
    @GetMapping("/session")
    public ResponseEntity<ApiResponse<AuthSession>> getSession(HttpServletRequest request) {
        try {
            var sessionOpt = cookieService.getSessionFromCookie(request);

            if (sessionOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(ApiResponse.error("No active session"));
            }

            AuthSession session = sessionOpt.get();

            // Check if token needs refresh
            if (session.isExpired() && session.getRefreshToken() != null) {
                log.debug("Token expired, refreshing...");
                try {
                    session = authenticationService.refreshAccessToken(session);
                } catch (Exception e) {
                    log.error("Error refreshing token", e);
                    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                            .body(ApiResponse.error("Session expired"));
                }
            }

            return ResponseEntity.ok(ApiResponse.success(session));

        } catch (Exception e) {
            log.error("Error retrieving session", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Failed to retrieve session"));
        }
    }

    /**
     * Logs out the user by clearing the local session and redirecting to Scalekit logout.
     *
     * @param request HTTP request
     * @param response HTTP response
     * @return Redirect to Scalekit logout URL
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Map<String, String>>> logout(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        try {
            // Get current session for ID token
            var sessionOpt = cookieService.getSessionFromCookie(request);

            // Clear the session cookie
            cookieService.clearSessionCookie(response);

            // Generate Scalekit logout URL if we have an ID token
            String logoutUrl = "/";
            if (sessionOpt.isPresent()) {
                AuthSession session = sessionOpt.get();
                String postLogoutRedirectUri = request.getScheme() + "://" +
                        request.getServerName() +
                        (request.getServerPort() != 80 && request.getServerPort() != 443
                                ? ":" + request.getServerPort() : "") +
                        "/?logged_out=true";

                logoutUrl = authenticationService.getLogoutUrl(
                        session.getIdToken(),
                        postLogoutRedirectUri
                );
            }

            log.info("User logged out successfully");

            return ResponseEntity.ok(ApiResponse.success(
                    "Logged out successfully",
                    Map.of("logoutUrl", logoutUrl)
            ));

        } catch (Exception e) {
            log.error("Error during logout", e);
            // Clear cookie anyway
            cookieService.clearSessionCookie(response);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(ApiResponse.error("Logout completed with errors"));
        }
    }
}
