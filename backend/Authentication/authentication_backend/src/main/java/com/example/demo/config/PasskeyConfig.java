package com.example.demo.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RelyingParty;
import com.yubico.webauthn.data.RelyingPartyIdentity;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Configuration(proxyBeanMethods = false)
public class PasskeyConfig {
    private static final Logger log = LoggerFactory.getLogger(PasskeyConfig.class);

    @Bean
    RelyingParty relyingParty(
            CredentialRepository credentials,
            @Value("${app.passkey.rp-id:}") String rpId,
            @Value("${app.passkey.rp-name:StudyY}") String rpName,
            @Value("${app.passkey.origins:}") String origins
    ) {
        if (rpId == null || rpId.isBlank()) {
            log.warn("app.passkey.rp-id is empty: passkey endpoints return 503");
            return null;
        }

        Set<String> originSet = Arrays.stream(
                        origins == null ? new String[0] : origins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .collect(Collectors.toCollection(HashSet::new));

        RelyingParty.RelyingPartyBuilder builder = RelyingParty.builder()
                .identity(RelyingPartyIdentity.builder()
                        .id(rpId.trim())
                        .name(rpName == null || rpName.isBlank() ? "StudyY" : rpName.trim())
                        .build())
                .credentialRepository(credentials);

        // De trong -> Yubico mac dinh chi chap nhan https://<rpId>.
        if (!originSet.isEmpty()) {
            builder.origins(originSet);
        }

        return builder.build();
    }
}
