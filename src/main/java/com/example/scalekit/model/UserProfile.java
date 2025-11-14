package com.example.scalekit.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * User profile information returned from Scalekit authentication.
 *
 * This model represents the authenticated user's profile data
 * obtained from Scalekit after successful authentication.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class UserProfile {

    /**
     * Unique user identifier from Scalekit
     */
    private String id;

    /**
     * User's email address
     */
    private String email;

    /**
     * User's full name
     */
    private String name;

    /**
     * User's given name (first name)
     */
    @JsonProperty("given_name")
    private String givenName;

    /**
     * User's family name (last name)
     */
    @JsonProperty("family_name")
    private String familyName;

    /**
     * URL to user's profile picture
     */
    private String picture;

    /**
     * Organization ID the user belongs to
     */
    @JsonProperty("org_id")
    private String orgId;

    /**
     * Organization name
     */
    @JsonProperty("org_name")
    private String orgName;

    /**
     * Whether the email has been verified
     */
    @JsonProperty("email_verified")
    private Boolean emailVerified;

    /**
     * Additional custom attributes
     */
    private Map<String, Object> metadata;
}
