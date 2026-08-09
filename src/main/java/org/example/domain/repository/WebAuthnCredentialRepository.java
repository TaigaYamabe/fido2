package org.example.domain.repository;

import org.example.domain.model.WebAuthnCredential;

import java.util.List;
import java.util.Optional;

/**
 * Repository interface for {@link WebAuthnCredential} persistence.
 */
public interface WebAuthnCredentialRepository {

    void insert(WebAuthnCredential credential);

    List<WebAuthnCredential> findByUserId(Long userId);

    Optional<WebAuthnCredential> findByCredentialId(String credentialId);

    void updateSignCount(String credentialId, long newSignCount);

    boolean existsByCredentialId(String credentialId);
}
