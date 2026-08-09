package org.example.app.webauthn;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.example.domain.service.WebAuthnAuthenticationService;
import org.example.domain.service.WebAuthnException;
import org.example.domain.service.WebAuthnRegistrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.savedrequest.HttpSessionRequestCache;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.util.Collections;
import java.util.Map;

/**
 * Handles FIDO2/WebAuthn registration and authentication REST endpoints
 * as well as the login/register page navigation.
 */
@Controller
@RequestMapping("/webauthn")
public class WebAuthnController {

    private static final Logger logger = LoggerFactory.getLogger(WebAuthnController.class);

    private static final String SESSION_ATTR_USERNAME = "registeredUsername";

    private final WebAuthnRegistrationService registrationService;
    private final WebAuthnAuthenticationService authenticationService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RequestCache requestCache = new HttpSessionRequestCache();

    @Autowired
    public WebAuthnController(WebAuthnRegistrationService registrationService,
                               WebAuthnAuthenticationService authenticationService) {
        this.registrationService = registrationService;
        this.authenticationService = authenticationService;
    }

    // -------------------------------------------------------------------------
    // Pages
    // -------------------------------------------------------------------------

    /** Registration page for FIDO2 credential (shown after account creation). */
    @GetMapping("/register")
    public String registerPage(HttpSession session, Model model) {
        String username = (String) session.getAttribute(SESSION_ATTR_USERNAME);
        if (username == null) {
            return "redirect:/register";
        }
        model.addAttribute("username", username);
        return "webauthn/register";
    }

    /** Login page. */
    @GetMapping("/login")
    public String loginPage(@RequestParam(value = "error", required = false) String error,
                            @RequestParam(value = "logout", required = false) String logout,
                            Model model) {
        if (error != null) {
            model.addAttribute("errorMessage", "Authentication failed. Please try again.");
        }
        if (logout != null) {
            model.addAttribute("successMessage", "You have been logged out.");
        }
        return "webauthn/login";
    }

    // -------------------------------------------------------------------------
    // Registration API
    // -------------------------------------------------------------------------

    /**
     * POST /webauthn/register/options
     * Returns PublicKeyCredentialCreationOptions JSON for the authenticated user.
     */
    @PostMapping(value = "/register/options",
                 produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> registrationOptions(HttpSession session) {
        String username = (String) session.getAttribute(SESSION_ATTR_USERNAME);
        if (username == null) {
            return errorResponse(HttpStatus.BAD_REQUEST, "No pending user registration in session");
        }
        try {
            String optionsJson = registrationService.startRegistration(username, session);
            return ResponseEntity.ok(optionsJson);
        } catch (WebAuthnException e) {
            logger.warn("Registration options error: {}", e.getMessage());
            return errorResponse(HttpStatus.BAD_REQUEST, "Failed to generate registration options");
        }
    }

    /**
     * POST /webauthn/register/verify
     * Verifies the attestation and saves the credential.
     */
    @PostMapping(value = "/register/verify",
                 consumes = MediaType.APPLICATION_JSON_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> registrationVerify(@RequestBody String responseJson,
                                                      HttpSession session) {
        try {
            registrationService.finishRegistration(responseJson, session);
            session.removeAttribute(SESSION_ATTR_USERNAME);
            return ResponseEntity.ok("{\"status\":\"ok\"}");
        } catch (WebAuthnException e) {
            logger.warn("Registration verification failed: {}", e.getMessage());
            return errorResponse(HttpStatus.BAD_REQUEST, "Registration verification failed");
        }
    }

    // -------------------------------------------------------------------------
    // Authentication API
    // -------------------------------------------------------------------------

    /**
     * POST /webauthn/login/options
     * Returns PublicKeyCredentialRequestOptions JSON for the given username.
     */
    @PostMapping(value = "/login/options",
                 consumes = MediaType.APPLICATION_JSON_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> loginOptions(@RequestBody String requestJson,
                                               HttpSession session) {
        try {
            Map<?, ?> body = objectMapper.readValue(requestJson, Map.class);
            String username = (String) body.get("username");
            if (username == null || username.isBlank()) {
                return errorResponse(HttpStatus.BAD_REQUEST, "username is required");
            }
            String optionsJson = authenticationService.startAuthentication(username, session);
            return ResponseEntity.ok(optionsJson);
        } catch (WebAuthnException e) {
            logger.warn("Login options error: {}", e.getMessage());
            return errorResponse(HttpStatus.BAD_REQUEST, "Failed to generate authentication options");
        } catch (Exception e) {
            logger.error("Unexpected error in loginOptions", e);
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error");
        }
    }

    /**
     * POST /webauthn/login/verify
     * Verifies the assertion and establishes the Spring Security session.
     */
    @PostMapping(value = "/login/verify",
                 consumes = MediaType.APPLICATION_JSON_VALUE,
                 produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<String> loginVerify(@RequestBody String responseJson,
                                               HttpSession session,
                                               HttpServletRequest request,
                                               HttpServletResponse response) {
        try {
            String username = authenticationService.finishAuthentication(responseJson, session);

            // Establish Spring Security authentication
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    username, null,
                    Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            // Persist the security context into the (new) session
            session.setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

            // Determine redirect URL (support SavedRequest for Spring Security redirect)
            SavedRequest savedRequest = requestCache.getRequest(request, response);
            String contextPath = request.getContextPath();
            String redirectUrl = (savedRequest != null)
                    ? savedRequest.getRedirectUrl()
                    : contextPath + "/home";
            return ResponseEntity.ok("{\"status\":\"ok\",\"redirectUrl\":\"" + redirectUrl + "\"}");

        } catch (WebAuthnException e) {
            logger.warn("Login verification failed: {}", e.getMessage());
            return errorResponse(HttpStatus.UNAUTHORIZED, "Authentication failed");
        } catch (Exception e) {
            logger.error("Unexpected error in loginVerify", e);
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error");
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private ResponseEntity<String> errorResponse(HttpStatus status, String message) {
        String json = "{\"status\":\"error\",\"message\":\"" +
                message.replace("\"", "\\\"") + "\"}";
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
    }
}
