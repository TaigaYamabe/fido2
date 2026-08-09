package org.example.domain.service;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.RelyingPartyIdentity;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Set;

/**
 * Creates the Yubico {@link RelyingParty} bean used by the WebAuthn services.
 * Configuration values are loaded from {@code webauthn.properties}.
 */
@Configuration
public class WebAuthnConfig {

    @Value("${webauthn.rpId}")
    private String rpId;

    @Value("${webauthn.rpName}")
    private String rpName;

    @Value("${webauthn.origin}")
    private String origin;

    // Inject by the Yubico CredentialRepository interface to avoid JDK proxy type mismatch.
    // Spring AOP wraps FidoCredentialRepository in a JDK dynamic proxy that exposes
    // only its interfaces; injecting by the concrete class type would fail.
    @Autowired
    @Qualifier("fidoCredentialRepository")
    private CredentialRepository fidoCredentialRepository;

    @Bean
    public RelyingParty relyingParty() {
        return RelyingParty.builder()
                .identity(RelyingPartyIdentity.builder()
                        .id(rpId)
                        .name(rpName)
                        .build())
                .credentialRepository(fidoCredentialRepository)
                .origins(Set.of(origin))
                .build();
    }
}
