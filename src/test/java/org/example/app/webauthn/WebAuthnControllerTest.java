package org.example.app.webauthn;

import org.example.domain.service.WebAuthnAuthenticationService;
import org.example.domain.service.WebAuthnException;
import org.example.domain.service.WebAuthnRegistrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link WebAuthnController}.
 */
@ExtendWith(MockitoExtension.class)
class WebAuthnControllerTest {

    @Mock
    private WebAuthnRegistrationService registrationService;

    @Mock
    private WebAuthnAuthenticationService authenticationService;

    @InjectMocks
    private WebAuthnController controller;

    @Test
    void registrationOptions_noSessionUsername_returnsBadRequest() {
        MockHttpSession session = new MockHttpSession();
        var response = controller.registrationOptions(session);
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void registrationOptions_serviceThrows_returnsBadRequest() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("registeredUsername", "alice");
        when(registrationService.startRegistration(eq("alice"), any()))
                .thenThrow(new WebAuthnException("error"));

        var response = controller.registrationOptions(session);
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void registrationOptions_success_returnsOk() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("registeredUsername", "alice");
        when(registrationService.startRegistration(eq("alice"), any()))
                .thenReturn("{\"publicKey\":{}}");

        var response = controller.registrationOptions(session);
        assertEquals(200, response.getStatusCode().value());
    }

    @Test
    void loginOptions_missingUsername_returnsBadRequest() {
        MockHttpSession session = new MockHttpSession();
        var response = controller.loginOptions("{}", session);
        assertEquals(400, response.getStatusCode().value());
    }

    @Test
    void loginVerify_authFails_returnsUnauthorized() {
        MockHttpSession session = new MockHttpSession();
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        when(authenticationService.finishAuthentication(any(), any()))
                .thenThrow(new WebAuthnException("sig fail"));

        var resp = controller.loginVerify("{}", session, request, response);
        assertEquals(401, resp.getStatusCode().value());
    }
}
