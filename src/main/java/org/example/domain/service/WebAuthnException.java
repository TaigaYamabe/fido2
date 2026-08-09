package org.example.domain.service;

/**
 * Thrown when a WebAuthn registration or authentication operation fails.
 */
public class WebAuthnException extends RuntimeException {

    public WebAuthnException(String message) {
        super(message);
    }

    public WebAuthnException(String message, Throwable cause) {
        super(message, cause);
    }
}
