package com.example.demo.repository;

import com.example.demo.entity.PasskeyCredential;

import com.yubico.webauthn.CredentialRepository;
import com.yubico.webauthn.RegisteredCredential;
import com.yubico.webauthn.data.AuthenticatorTransport;
import com.yubico.webauthn.data.ByteArray;
import com.yubico.webauthn.data.PublicKeyCredentialDescriptor;
import com.yubico.webauthn.data.exception.Base64UrlException;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** Adapter between WebAuthn credentials and persisted passkeys. */
@Component
public class JpaCredentialRepository implements CredentialRepository {
    private final PasskeyCredentialRepository passkeyRepository;

    public JpaCredentialRepository(PasskeyCredentialRepository passkeyRepository) {
        this.passkeyRepository = passkeyRepository;
    }

    @Override
    public Set<PublicKeyCredentialDescriptor> getCredentialIdsForUsername(String username) {
        return parseUserId(username)
                .map(id -> passkeyRepository.findAllByUser_IdOrderByCreatedAtDesc(id)
                        .stream()
                        .map(JpaCredentialRepository::toDescriptor)
                        .collect(Collectors.toSet()))
                .orElseGet(Set::of);
    }

    @Override
    public Optional<ByteArray> getUserHandleForUsername(String username) {
        return parseUserId(username)
                .flatMap(id -> passkeyRepository
                        .findAllByUser_IdOrderByCreatedAtDesc(id)
                        .stream()
                        .findFirst())
                .map(row -> decode(row.getUserHandle()));
    }

    @Override
    public Optional<String> getUsernameForUserHandle(ByteArray userHandle) {
        return passkeyRepository
                .findAllByUserHandle(userHandle.getBase64Url())
                .stream()
                .findFirst()
                .map(row -> String.valueOf(row.getUser().getId()));
    }

    @Override
    public Optional<RegisteredCredential> lookup(
            ByteArray credentialId,
            ByteArray userHandle
    ) {
        return passkeyRepository
                .findByCredentialId(credentialId.getBase64Url())
                .filter(row -> row.getUserHandle().equals(userHandle.getBase64Url()))
                .map(JpaCredentialRepository::toRegistered);
    }

    @Override
    public Set<RegisteredCredential> lookupAll(ByteArray credentialId) {
        return passkeyRepository
                .findByCredentialId(credentialId.getBase64Url())
                .map(JpaCredentialRepository::toRegistered)
                .map(Set::of)
                .orElseGet(Set::of);
    }

    private Optional<Long> parseUserId(String username) {
        try {
            return Optional.of(Long.parseLong(username));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }
    public static ByteArray decode(String base64Url) {
        try {
            return ByteArray.fromBase64Url(base64Url);
        } catch (Base64UrlException e) {
            throw new IllegalStateException("Corrupt passkey value in database", e);
        }
    }

    private static Set<AuthenticatorTransport> parseTransports(String stored) {
        Set<AuthenticatorTransport> set = new TreeSet<>();
        if (stored == null || stored.isBlank()) {
            return set;
        }
        for (String id : stored.split(",")) {
            if (!id.isBlank()) {
                set.add(AuthenticatorTransport.of(id.trim()));
            }
        }
        return set;
    }

    public static PublicKeyCredentialDescriptor toDescriptor(PasskeyCredential row) {
        PublicKeyCredentialDescriptor.PublicKeyCredentialDescriptorBuilder b =
                PublicKeyCredentialDescriptor.builder().id(decode(row.getCredentialId()));
        Set<AuthenticatorTransport> transports = parseTransports(row.getTransports());
        if (!transports.isEmpty()) {
            b.transports(transports);
        }
        return b.build();
    }

    private static RegisteredCredential toRegistered(PasskeyCredential row) {
        return RegisteredCredential.builder()
                .credentialId(decode(row.getCredentialId()))
                .userHandle(decode(row.getUserHandle()))
                .publicKeyCose(new ByteArray(row.getPublicKeyCose()))
                .signatureCount(row.getSignCount())
                .transports(parseTransports(row.getTransports()))
                .build();
    }
}
