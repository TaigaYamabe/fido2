package org.example.domain.service;

import com.yubico.webauthn.AssertionRequest;
import com.yubico.webauthn.AssertionResult;
import com.yubico.webauthn.FinishAssertionOptions;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.StartAssertionOptions;
import com.yubico.webauthn.data.PublicKeyCredential;
import com.yubico.webauthn.exception.AssertionFailedException;
import jakarta.servlet.http.HttpSession;
import org.example.domain.repository.WebAuthnCredentialRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Implementation of {@link WebAuthnAuthenticationService}.
 */
@Service
@Transactional
public class WebAuthnAuthenticationServiceImpl implements WebAuthnAuthenticationService {

    private static final Logger logger = LoggerFactory.getLogger(WebAuthnAuthenticationServiceImpl.class);

    /** Session attribute key for the stored assertion request JSON. */
    static final String SESSION_KEY_ASSERTION_REQUEST = "WEBAUTHN_ASSERTION_REQUEST";

    private final RelyingParty relyingParty;
    private final WebAuthnCredentialRepository credentialRepository;

    @Autowired
    public WebAuthnAuthenticationServiceImpl(RelyingParty relyingParty,
                                              WebAuthnCredentialRepository credentialRepository) {
        this.relyingParty = relyingParty;
        this.credentialRepository = credentialRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public String startAuthentication(String username, HttpSession session) {
        AssertionRequest assertionRequest = relyingParty.startAssertion(
                StartAssertionOptions.builder()
                        .username(username)
                        .build());

        try {
            String requestJson = assertionRequest.toJson();
            String credentialsGetJson = assertionRequest.toCredentialsGetJson();
            session.setAttribute(SESSION_KEY_ASSERTION_REQUEST, requestJson);
            logger.info("Authentication challenge generated for username={}", username);
            logger.info("toCredentialsGetJson output: {}", credentialsGetJson);
            return credentialsGetJson;
        } catch (Exception e) {
            throw new WebAuthnException("Failed to serialize assertion request", e);
        }
    }

    @Override
    public String finishAuthentication(String responseJson, HttpSession session) {
        String storedRequestJson = (String) session.getAttribute(SESSION_KEY_ASSERTION_REQUEST);
        if (storedRequestJson == null) {
            throw new WebAuthnException("No pending authentication found in session");
        }
        // Invalidate the challenge immediately (single-use)
        session.removeAttribute(SESSION_KEY_ASSERTION_REQUEST);

        AssertionRequest assertionRequest;
        try {
            assertionRequest = AssertionRequest.fromJson(storedRequestJson);
        } catch (Exception e) {
            throw new WebAuthnException("Failed to deserialize stored assertion request", e);
        }

        try {
            // Ensure clientExtensionResults is present (required by webauthn-server-core 2.0.0)
            if (!responseJson.contains("clientExtensionResults")) {
                responseJson = responseJson.replaceFirst("\\}\\s*$", ",\"clientExtensionResults\":{}}");
            }
            PublicKeyCredential<?, ?> pkc =
                    PublicKeyCredential.parseAssertionResponseJson(responseJson);

            AssertionResult result = relyingParty.finishAssertion(
                    FinishAssertionOptions.builder()
                            .request(assertionRequest)
                            .response((PublicKeyCredential<
                                    com.yubico.webauthn.data.AuthenticatorAssertionResponse,
                                    com.yubico.webauthn.data.ClientAssertionExtensionOutputs>)
                                    pkc)
                            .build());

            if (!result.isSuccess()) {
                throw new WebAuthnException("Authentication verification did not succeed");
            }

            // webauthn-server-core 2.0.0 exposes getCredentialId() directly on AssertionResult
            String credentialIdBase64 = result.getCredentialId().getBase64Url();
            long newSignCount = result.getSignatureCount();
            credentialRepository.updateSignCount(credentialIdBase64, newSignCount);

            String username = result.getUsername();
            logger.info("Authentication successful for username={}, credentialId={}, signCount={}",
                    username, credentialIdBase64, newSignCount);
            return username;

        } catch (AssertionFailedException e) {
            logger.warn("WebAuthn authentication verification failed: {}", e.getMessage());
            throw new WebAuthnException("Authentication verification failed: " + e.getMessage(), e);
        } catch (WebAuthnException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Unexpected error during authentication finish", e);
            throw new WebAuthnException("Authentication failed", e);
        }
    }
}
