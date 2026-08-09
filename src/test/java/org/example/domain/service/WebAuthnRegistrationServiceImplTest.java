package org.example.domain.service;

import com.yubico.webauthn.RelyingParty;
import jakarta.servlet.http.HttpSession;
import org.example.domain.repository.WebAuthnCredentialRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link WebAuthnRegistrationServiceImpl} – session and error handling only.
 * Full cryptographic verification is covered by integration tests with a real RelyingParty.
 */
@ExtendWith(MockitoExtension.class)
class WebAuthnRegistrationServiceImplTest {

    @Mock
    private RelyingParty relyingParty;

    @Mock
    private UserService userService;

    @Mock
    private WebAuthnCredentialRepository credentialRepository;

    @Mock
    private HttpSession session;

    private WebAuthnRegistrationServiceImpl registrationService;

    @BeforeEach
    void setUp() {
        registrationService = new WebAuthnRegistrationServiceImpl(
                relyingParty, userService, credentialRepository);
    }

    @Test
    void startRegistration_userNotFound_throwsWebAuthnException() {
        when(userService.findByUsername("unknown")).thenReturn(null);

        assertThrows(WebAuthnException.class,
                () -> registrationService.startRegistration("unknown", session));
    }

    @Test
    void finishRegistration_noSessionOptions_throwsWebAuthnException() {
        when(session.getAttribute(WebAuthnRegistrationServiceImpl.SESSION_KEY_REGISTRATION_OPTIONS))
                .thenReturn(null);

        assertThrows(WebAuthnException.class,
                () -> registrationService.finishRegistration("{}", session));
    }

    @Test
    void finishRegistration_invalidOptionsJson_throwsWebAuthnException() {
        when(session.getAttribute(WebAuthnRegistrationServiceImpl.SESSION_KEY_REGISTRATION_OPTIONS))
                .thenReturn("NOT_VALID_JSON");

        assertThrows(WebAuthnException.class,
                () -> registrationService.finishRegistration("{}", session));
        // Challenge must have been removed from session
        verify(session).removeAttribute(WebAuthnRegistrationServiceImpl.SESSION_KEY_REGISTRATION_OPTIONS);
    }
}
