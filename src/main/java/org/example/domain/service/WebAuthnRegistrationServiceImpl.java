package org.example.domain.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yubico.webauthn.FinishRegistrationOptions;
import com.yubico.webauthn.RegistrationResult;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.StartRegistrationOptions;
import com.yubico.webauthn.data.AuthenticatorSelectionCriteria;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.data.PublicKeyCredentialCreationOptions;
import com.yubico.webauthn.data.ResidentKeyRequirement;
import com.yubico.webauthn.data.UserIdentity;
import com.yubico.webauthn.data.UserVerificationRequirement;
import com.yubico.webauthn.exception.RegistrationFailedException;
import jakarta.servlet.http.HttpSession;
import org.example.domain.model.User;
import org.example.domain.model.WebAuthnCredential;
import org.example.domain.repository.WebAuthnCredentialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link WebAuthnRegistrationService}.
 */
@Service
@Transactional
public class WebAuthnRegistrationServiceImpl implements WebAuthnRegistrationService {

    private static final Logger logger = LoggerFactory.getLogger(WebAuthnRegistrationServiceImpl.class);

    /** Session attribute key for the stored registration options JSON. */
    static final String SESSION_KEY_REGISTRATION_OPTIONS = "WEBAUTHN_REGISTRATION_OPTIONS";

    private final RelyingParty relyingParty;
    private final UserService userService;
    private final WebAuthnCredentialRepository credentialRepository;
    private final ObjectMapper jsonMapper;

    @Autowired
    public WebAuthnRegistrationServiceImpl(RelyingParty relyingParty,
                                            UserService userService,
                                            WebAuthnCredentialRepository credentialRepository) {
        this.relyingParty = relyingParty;
        this.userService = userService;
        this.credentialRepository = credentialRepository;
        this.jsonMapper = new ObjectMapper().findAndRegisterModules();
    }

    @Override
    @Transactional(readOnly = true)
    public String startRegistration(String username, HttpSession session) {
        User user = userService.findByUsername(username);
        if (user == null) {
            throw new WebAuthnException("User not found: " + username);
        }

        ByteArray userHandle = new ByteArray(FidoCredentialRepository.longToBytes(user.getId()));

        PublicKeyCredentialCreationOptions options = relyingParty.startRegistration(
                StartRegistrationOptions.builder()
                        .user(UserIdentity.builder()
                                .name(user.getUsername())
                                .displayName(user.getUsername())
                                .id(userHandle)
                                .build())
                        .authenticatorSelection(AuthenticatorSelectionCriteria.builder()
                                .residentKey(ResidentKeyRequirement.PREFERRED)
                                .userVerification(UserVerificationRequirement.PREFERRED)
                                .build())
                        .build());

        try {
            String optionsJson = options.toCredentialsCreateJson();
            session.setAttribute(SESSION_KEY_REGISTRATION_OPTIONS, options.toJson());
            logger.debug("Registration options generated for username={}", username);
            return optionsJson;
        } catch (JsonProcessingException e) {
            throw new WebAuthnException("Failed to serialize registration options", e);
        }
    }

    @Override
    public void finishRegistration(String responseJson, HttpSession session) {
        String storedOptionsJson = (String) session.getAttribute(SESSION_KEY_REGISTRATION_OPTIONS);
        if (storedOptionsJson == null) {
            throw new WebAuthnException("No pending registration found in session");
        }
        // Invalidate the challenge immediately (single-use)
        session.removeAttribute(SESSION_KEY_REGISTRATION_OPTIONS);

        PublicKeyCredentialCreationOptions options;
        try {
            options = PublicKeyCredentialCreationOptions.fromJson(storedOptionsJson);
        } catch (Exception e) {
            throw new WebAuthnException("Failed to deserialize stored registration options", e);
        }

        try {
            // Ensure clientExtensionResults is present (required by webauthn-server-core 2.0.0)
            if (!responseJson.contains("clientExtensionResults")) {
                responseJson = responseJson.replaceFirst("\\}\\s*$", ",\"clientExtensionResults\":{}}");
            }
            PublicKeyCredential<?, ?> pkc =
                    PublicKeyCredential.parseRegistrationResponseJson(responseJson);

            RegistrationResult result = relyingParty.finishRegistration(
                    FinishRegistrationOptions.builder()
                            .request(options)
                            .response((PublicKeyCredential<
                                    com.yubico.webauthn.data.AuthenticatorAttestationResponse,
                                    com.yubico.webauthn.data.ClientRegistrationExtensionOutputs>)
                                    pkc)
                            .build());

            // Derive user ID from the user handle encoded in the options
            long userId = FidoCredentialRepository.bytesToLong(options.getUser().getId().getBytes());

            WebAuthnCredential credential = new WebAuthnCredential();
            credential.setUserId(userId);
            credential.setCredentialId(result.getKeyId().getId().getBase64Url());
            credential.setPublicKey(result.getPublicKeyCose().getBase64Url());
            credential.setSignCount(result.getSignatureCount());

            // Store transport hints if available
            result.getKeyId().getTransports().ifPresent(transports -> {
                String transportStr = transports.stream()
                        .map(t -> t.getId())
                        .reduce((a, b) -> a + "," + b)
                        .orElse(null);
                credential.setTransports(transportStr);
            });

            credentialRepository.insert(credential);
            logger.info("Credential registered for userId={}, credentialId={}", userId,
                    result.getKeyId().getId().getBase64Url());

        } catch (RegistrationFailedException e) {
            logger.warn("WebAuthn registration verification failed: {}", e.getMessage());
            throw new WebAuthnException("Registration verification failed: " + e.getMessage(), e);
        } catch (Exception e) {
            logger.error("Unexpected error during registration finish", e);
            throw new WebAuthnException("Registration failed", e);
        }
    }
}
