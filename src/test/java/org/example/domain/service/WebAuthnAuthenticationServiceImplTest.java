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
 * Unit tests for {@link WebAuthnAuthenticationServiceImpl} – session and error handling only.
 */
@ExtendWith(MockitoExtension.class)
class WebAuthnAuthenticationServiceImplTest {

    @Mock
    private RelyingParty relyingParty;

    @Mock
    private WebAuthnCredentialRepository credentialRepository;

    @Mock
    private HttpSession session;

    private WebAuthnAuthenticationServiceImpl authService;

    @BeforeEach
    void setUp() {
        authService = new WebAuthnAuthenticationServiceImpl(relyingParty, credentialRepository);
    }

    @Test
    void finishAuthentication_noSessionRequest_throwsWebAuthnException() {
        when(session.getAttribute(WebAuthnAuthenticationServiceImpl.SESSION_KEY_ASSERTION_REQUEST))
                .thenReturn(null);

        assertThrows(WebAuthnException.class,
                () -> authService.finishAuthentication("{}", session));
    }

    @Test
    void finishAuthentication_invalidStoredJson_throwsWebAuthnException() {
        when(session.getAttribute(WebAuthnAuthenticationServiceImpl.SESSION_KEY_ASSERTION_REQUEST))
                .thenReturn("NOT_VALID_JSON");

        assertThrows(WebAuthnException.class,
                () -> authService.finishAuthentication("{}", session));
        // Challenge must have been removed
        verify(session).removeAttribute(WebAuthnAuthenticationServiceImpl.SESSION_KEY_ASSERTION_REQUEST);
    }
}
