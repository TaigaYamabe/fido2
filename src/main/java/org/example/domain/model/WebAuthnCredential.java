package org.example.domain.model;

import java.time.LocalDateTime;

/**
 * Registered FIDO2/WebAuthn credential entity.
 * The private key is never stored here; only the public key (COSE format) is persisted.
 */
public class WebAuthnCredential {

    private Long id;
    private Long userId;
    /** Base64URL-encoded credential ID from the authenticator. */
    private String credentialId;
    /** Base64URL-encoded COSE public key bytes. */
    private String publicKey;
    private long signCount;
    /** Comma-separated transport hints (e.g. "usb,internal"). May be null. */
    private String transports;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public WebAuthnCredential() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getCredentialId() { return credentialId; }
    public void setCredentialId(String credentialId) { this.credentialId = credentialId; }

    public String getPublicKey() { return publicKey; }
    public void setPublicKey(String publicKey) { this.publicKey = publicKey; }

    public long getSignCount() { return signCount; }
    public void setSignCount(long signCount) { this.signCount = signCount; }

    public String getTransports() { return transports; }
    public void setTransports(String transports) { this.transports = transports; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
