package org.example.domain.service;

import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import jakarta.servlet.http.HttpSession;

/**
 * Service interface for WebAuthn credential registration.
 */
public interface WebAuthnRegistrationService {

    /**
     * Generates {@link PublicKeyCredentialCreationOptions} for a given user,
     * stores them in the HTTP session, and returns the JSON string ready for the browser.
     *
     * @param username the already-registered application username
     * @param session  the current HTTP session (used to store the challenge temporarily)
     * @return JSON representation of PublicKeyCredentialCreationOptions
     */
    String startRegistration(String username, HttpSession session);

    /**
     * Verifies the attestation response from the browser and persists the credential.
     *
     * @param responseJson the JSON body sent by navigator.credentials.create()
     * @param session      the HTTP session containing the stored options
     * @throws WebAuthnException if any verification step fails
     */
    void finishRegistration(String responseJson, HttpSession session);
}
