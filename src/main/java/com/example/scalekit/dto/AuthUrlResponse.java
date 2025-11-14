package com.example.scalekit.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response containing the Scalekit hosted authentication URL.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthUrlResponse {

    /**
     * URL to redirect users for authentication
     */
    private String authUrl;

    /**
     * State parameter for CSRF protection
     */
    private String state;
}
