package com.example.scalekit.interceptor;

import com.example.scalekit.model.AuthSession;
import com.example.scalekit.service.AuthenticationService;
import com.example.scalekit.service.CookieService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Map;

/**
 * Interceptor for authenticating and authorizing API requests.
 *
 * This interceptor:
 * - Validates that a session cookie exists and is valid
 * - Automatically refreshes expired access tokens
 * - Updates the session cookie with refreshed tokens
 * - Makes the authenticated session available to controllers via request attributes
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuthenticationInterceptor implements HandlerInterceptor {

    private final CookieService cookieService;
    private final AuthenticationService authenticationService;
    private final ObjectMapper objectMapper;

    public static final String SESSION_ATTRIBUTE = "authenticated_session";

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {

        // Allow OPTIONS requests (CORS preflight)
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }

        try {
            // Get session from cookie
            var sessionOpt = cookieService.getSessionFromCookie(request);

            if (sessionOpt.isEmpty()) {
                log.debug("No valid session found for request: {}", request.getRequestURI());
                sendUnauthorizedResponse(response, "Authentication required");
                return false;
            }

            AuthSession session = sessionOpt.get();

            // Check if token is expired and needs refresh
            if (session.isExpired()) {
                log.debug("Access token expired, attempting refresh");

                if (session.getRefreshToken() == null) {
                    log.warn("No refresh token available, session expired");
                    sendUnauthorizedResponse(response, "Session expired");
                    return false;
                }

                try {
                    // Refresh the access token
                    session = authenticationService.refreshAccessToken(session);

                    // Update cookie with new tokens
                    cookieService.setSessionCookie(response, session);

                    log.debug("Access token refreshed successfully");

                } catch (Exception e) {
                    log.error("Failed to refresh access token", e);
                    sendUnauthorizedResponse(response, "Session expired, please login again");
                    return false;
                }
            }

            // Make session available to controllers
            request.setAttribute(SESSION_ATTRIBUTE, session);

            log.debug("Request authenticated for user: {}", session.getUserProfile().getEmail());
            return true;

        } catch (Exception e) {
            log.error("Error in authentication interceptor", e);
            sendUnauthorizedResponse(response, "Authentication failed");
            return false;
        }
    }

    /**
     * Sends a JSON error response with 401 status.
     */
    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> errorResponse = Map.of(
                "success", false,
                "message", message,
                "status", 401
        );

        response.getWriter().write(objectMapper.writeValueAsString(errorResponse));
    }
}
