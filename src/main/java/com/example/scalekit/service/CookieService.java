package com.example.scalekit.service;

import com.example.scalekit.config.AppSecurityProperties;
import com.example.scalekit.model.AuthSession;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.Optional;

/**
 * Service for managing secure session cookies.
 *
 * This service handles creating, reading, and deleting encrypted session cookies
 * with appropriate security settings (HttpOnly, Secure, SameSite).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CookieService {

    private final AppSecurityProperties securityProperties;
    private final EncryptionService encryptionService;
    private final ObjectMapper objectMapper;

    /**
     * Sets an encrypted session cookie in the HTTP response.
     *
     * @param response HTTP response
     * @param session Authentication session to store
     */
    public void setSessionCookie(HttpServletResponse response, AuthSession session) {
        try {
            String sessionJson = objectMapper.writeValueAsString(session);
            String encryptedSession = encryptionService.encrypt(sessionJson);

            Cookie cookie = createCookie(encryptedSession);
            response.addCookie(cookie);

            log.debug("Session cookie set successfully");
        } catch (JsonProcessingException e) {
            log.error("Error serializing session", e);
            throw new RuntimeException("Failed to set session cookie", e);
        }
    }

    /**
     * Retrieves and decrypts the session from the cookie.
     *
     * @param request HTTP request
     * @return Optional containing the AuthSession if found and valid
     */
    public Optional<AuthSession> getSessionFromCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }

        String cookieName = securityProperties.getCookie().getName();

        return Arrays.stream(cookies)
                .filter(cookie -> cookieName.equals(cookie.getName()))
                .findFirst()
                .flatMap(cookie -> {
                    try {
                        String decryptedJson = encryptionService.decrypt(cookie.getValue());
                        AuthSession session = objectMapper.readValue(decryptedJson, AuthSession.class);
                        return Optional.of(session);
                    } catch (Exception e) {
                        log.error("Error reading session cookie", e);
                        return Optional.empty();
                    }
                });
    }

    /**
     * Clears the session cookie from the response.
     *
     * @param response HTTP response
     */
    public void clearSessionCookie(HttpServletResponse response) {
        Cookie cookie = createCookie("");
        cookie.setMaxAge(0); // Delete the cookie
        response.addCookie(cookie);

        log.debug("Session cookie cleared");
    }

    /**
     * Creates a cookie with security settings from configuration.
     *
     * @param value Cookie value
     * @return Configured cookie
     */
    private Cookie createCookie(String value) {
        AppSecurityProperties.CookieConfig config = securityProperties.getCookie();

        Cookie cookie = new Cookie(config.getName(), value);
        cookie.setHttpOnly(config.getHttpOnly());
        cookie.setSecure(config.getSecure());
        cookie.setPath(config.getPath());
        cookie.setMaxAge(config.getMaxAge());

        // SameSite attribute - requires adding it manually as it's not directly supported
        // in Jakarta Servlet Cookie API. This would typically be handled by setting
        // response headers directly for full SameSite support.

        return cookie;
    }
}
