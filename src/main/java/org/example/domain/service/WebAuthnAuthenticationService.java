package org.example.domain.service;

import jakarta.servlet.http.HttpSession;

/**
 * Service interface for WebAuthn authentication.
 */
public interface WebAuthnAuthenticationService {

    /**
     * Starts authentication by generating challenge options for the given username.
     *
     * @param username the user attempting to log in
     * @param session  the current HTTP session (used to store the challenge temporarily)
     * @return JSON representation of PublicKeyCredentialRequestOptions
     */
    String startAuthentication(String username, HttpSession session);

    /**
     * Verifies the authenticator assertion and, on success, establishes the Spring Security
     * authentication context (log-in the user).
     *
     * @param responseJson the JSON body sent by navigator.credentials.get()
     * @param session      the HTTP session containing the stored assertion request
     * @return the authenticated username
     * @throws WebAuthnException if any verification step fails
     */
    String finishAuthentication(String responseJson, HttpSession session);
}
