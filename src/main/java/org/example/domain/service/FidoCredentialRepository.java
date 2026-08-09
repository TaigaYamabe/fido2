package org.example.domain.service;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.AuthenticatorTransport;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import com.yubico.webauthn.data.PublicKeyCredentialType;
import org.example.domain.model.User;
import org.example.domain.model.WebAuthnCredential;
import org.example.domain.repository.UserRepository;
import org.example.domain.repository.WebAuthnCredentialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Bridges the Yubico WebAuthn {@link CredentialRepository} interface with
 * the application's {@link WebAuthnCredentialRepository} (JdbcTemplate-based).
 */
@Repository("fidoCredentialRepository")
@Transactional(readOnly = true)
public class FidoCredentialRepository implements CredentialRepository {

    private static final Logger logger = LoggerFactory.getLogger(FidoCredentialRepository.class);

    private final WebAuthnCredentialRepository credentialRepository;
    private final UserRepository userRepository;

    @Autowired
    public FidoCredentialRepository(WebAuthnCredentialRepository credentialRepository,
                                     UserRepository userRepository) {
        this.credentialRepository = credentialRepository;
        this.userRepository = userRepository;
    }

    @Override
    public Set<PublicKeyCredentialDescriptor> getCredentialIdsForUsername(String username) {
        Optional<User> userOpt = userRepository.findByUsername(username);
        if (userOpt.isEmpty()) {
            logger.warn("User not found for username={} during getCredentialIdsForUsername", username);
            return Collections.emptySet();
        }
        List<WebAuthnCredential> credentials = credentialRepository.findByUserId(userOpt.get().getId());
        logger.debug("Found {} credential(s) for username={}", credentials.size(), username);
        Set<PublicKeyCredentialDescriptor> descriptors = new HashSet<>();
        for (WebAuthnCredential c : credentials) {
            try {
                PublicKeyCredentialDescriptor.PublicKeyCredentialDescriptorBuilder builder =
                        PublicKeyCredentialDescriptor.builder()
                                .id(ByteArray.fromBase64Url(c.getCredentialId()))
                                .type(PublicKeyCredentialType.PUBLIC_KEY);

                // Include transport hints so the browser routes to the correct authenticator
                if (c.getTransports() != null && !c.getTransports().isEmpty()) {
                    Set<AuthenticatorTransport> transports = Arrays.stream(c.getTransports().split(","))
                            .map(String::trim)
                            .filter(t -> !t.isEmpty())
                            .map(t -> {
                                switch (t) {
                                    case "usb": return AuthenticatorTransport.USB;
                                    case "nfc": return AuthenticatorTransport.NFC;
                                    case "ble": return AuthenticatorTransport.BLE;
                                    case "internal": return AuthenticatorTransport.INTERNAL;
                                    default: return null;
                                }
                            })
                            .filter(t -> t != null)
                            .collect(Collectors.toSet());
                    if (!transports.isEmpty()) {
                        builder.transports(transports);
                    }
                }
                descriptors.add(builder.build());
            } catch (Exception e) {
                logger.warn("Skipping malformed credential id for user={}", username, e);
            }
        }
        return descriptors;
    }

    @Override
    public Optional<ByteArray> getUserHandleForUsername(String username) {
        return userRepository.findByUsername(username)
                .map(u -> new ByteArray(longToBytes(u.getId())));
    }

    @Override
    public Optional<String> getUsernameForUserHandle(ByteArray userHandle) {
        long userId = bytesToLong(userHandle.getBytes());
        return userRepository.findById(userId)
                .map(User::getUsername);
    }

    @Override
    public Optional<RegisteredCredential> lookup(ByteArray credentialId, ByteArray userHandle) {
        String credIdBase64 = credentialId.getBase64Url();
        return credentialRepository.findByCredentialId(credIdBase64)
                .map(c -> {
                    try {
                        return RegisteredCredential.builder()
                                .credentialId(ByteArray.fromBase64Url(c.getCredentialId()))
                                .userHandle(userHandle)
                                .publicKeyCose(ByteArray.fromBase64Url(c.getPublicKey()))
                                .signatureCount(c.getSignCount())
                                .build();
                    } catch (Exception e) {
                        logger.error("Failed to build RegisteredCredential for credentialId={}", credIdBase64, e);
                        return null;
                    }
                });
    }

    @Override
    public Set<RegisteredCredential> lookupAll(ByteArray credentialId) {
        String credIdBase64 = credentialId.getBase64Url();
        Optional<WebAuthnCredential> opt = credentialRepository.findByCredentialId(credIdBase64);
        if (opt.isEmpty()) {
            return Collections.emptySet();
        }
        WebAuthnCredential c = opt.get();
        try {
            RegisteredCredential rc = RegisteredCredential.builder()
                    .credentialId(ByteArray.fromBase64Url(c.getCredentialId()))
                    .userHandle(new ByteArray(longToBytes(c.getUserId())))
                    .publicKeyCose(ByteArray.fromBase64Url(c.getPublicKey()))
                    .signatureCount(c.getSignCount())
                    .build();
            Set<RegisteredCredential> result = new HashSet<>();
            result.add(rc);
            return result;
        } catch (Exception e) {
            logger.error("Failed to build RegisteredCredential for credentialId={}", credIdBase64, e);
            return Collections.emptySet();
        }
    }

    // --- helpers for user handle (8-byte big-endian long) ---

    static byte[] longToBytes(long value) {
        byte[] bytes = new byte[8];
        for (int i = 7; i >= 0; i--) {
            bytes[i] = (byte) (value & 0xFF);
            value >>= 8;
        }
        return bytes;
    }

    static long bytesToLong(byte[] bytes) {
        long value = 0;
        for (int i = 0; i < Math.min(bytes.length, 8); i++) {
            value = (value << 8) | (bytes[i] & 0xFF);
        }
        return value;
    }
}
