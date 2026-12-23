package com.example.demo;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.totp.TotpService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.Signature;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Base64;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu tich hop dang nhap bang ma khoa (passkey).
 *
 * Mot "authenticator phan mem" trong test tu sinh khoa ES256, dung
 * attestation "none" va ky assertion that, nen thu vien Yubico kiem tra chu
 * ky, challenge, rpId hash, origin va bo dem chu ky that su. Phan khong the
 * kiem tra o day la hanh vi cua Credential Manager / Google Password Manager
 * tren thiet bi.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:studyy_passkey_test"
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
class PasskeyIntegrationTest {

    private static final String PHONE = "0938777002";
    private static final String EMAIL = "passkey.user@example.com";
    private static final String PASSWORD = "MatKhau123";

    private static final String RP_ID = "passkey.test";
    private static final String ANDROID_ORIGIN =
            "android:apk-key-hash:dGVzdC1oYXNoLWtoYW5nLXRoYXQ";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @Autowired
    private UserRepository userRepository;

    private static String accessToken;
    private static SoftAuthenticator authenticator;
    private static long passkeyId;

    @Test
    @Order(1)
    void registrationOptionsRequireLogin() throws Exception {
        mockMvc.perform(post("/api/v1/auth/passkeys/register/options"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/auth/passkeys"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(2)
    void loginOptionsArePublicAndDiscoverable() throws Exception {

        JsonNode data = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);

        assertFalse(data.get("requestId").asText().isBlank());

        JsonNode options = objectMapper.readTree(data.get("options").asText());

        // Credential Manager nhan thang noi dung ben trong, khong co lop "publicKey".
        assertTrue(options.get("publicKey") == null);
        assertEquals(RP_ID, options.get("rpId").asText());
        assertFalse(options.get("challenge").asText().isBlank());
        // Khong gioi han danh sach -> ma khoa kham pha duoc, khong can username.
        JsonNode allow = options.get("allowCredentials");
        assertTrue(allow == null || allow.size() == 0);
    }

    @Test
    @Order(3)
    void registerAndConfirmAccount() throws Exception {

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Pham",
                  "firstName": "Khoa",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, EMAIL, PASSWORD, PASSWORD),
                null,
                201
        );

        String secret = register.get("totp").get("secret").asText();

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(PHONE, totpService.generateCodeForStep(
                        secret, totpService.currentTimeStep())),
                null,
                200
        );

        accessToken = login();
    }

    @Test
    @Order(4)
    void registerPasskeyAndListIt() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/passkeys/register/options", null, accessToken, 200);

        String requestId = data.get("requestId").asText();
        JsonNode options = objectMapper.readTree(data.get("options").asText());

        assertEquals(RP_ID, options.get("rp").get("id").asText());
        assertEquals("required",
                options.get("authenticatorSelection").get("residentKey").asText());

        authenticator = new SoftAuthenticator(
                b64urlDecode(options.get("user").get("id").asText()));

        String credentialJson = authenticator.registrationResponse(
                options.get("challenge").asText());

        JsonNode info = postJson(
                "/api/v1/auth/passkeys/register/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", requestId,
                        "credential", credentialJson,
                        "name", "May test"
                )),
                accessToken,
                201
        );

        passkeyId = info.get("id").asLong();
        assertEquals("May test", info.get("name").asText());
        assertTrue(info.get("lastUsedAt") == null || info.get("lastUsedAt").isNull());

        JsonNode list = getJson("/api/v1/auth/passkeys", accessToken);
        assertEquals(1, list.size());
        assertEquals(passkeyId, list.get(0).get("id").asLong());
        // Khong lo credential id hay khoa cong khai ra ngoai.
        assertTrue(list.get(0).get("credentialId") == null);
        assertTrue(list.get(0).get("publicKeyCose") == null);
    }

    @Test
    @Order(5)
    void registrationChallengeIsSingleUse() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/passkeys/register/options", null, accessToken, 200);

        String requestId = data.get("requestId").asText();
        JsonNode options = objectMapper.readTree(data.get("options").asText());

        // Authenticator khac (chua co trong server) dang ky voi challenge dung.
        SoftAuthenticator second = new SoftAuthenticator(
                b64urlDecode(options.get("user").get("id").asText()));

        String body = objectMapper.writeValueAsString(Map.of(
                "requestId", requestId,
                "credential", second.registrationResponse(
                        options.get("challenge").asText())
        ));

        postJson("/api/v1/auth/passkeys/register/finish", body, accessToken, 201);

        // Gui lai y het: challenge da bi xoa.
        postJson("/api/v1/auth/passkeys/register/finish", body, accessToken, 400);

        assertEquals(2, getJson("/api/v1/auth/passkeys", accessToken).size());

        // Xoa ma khoa thu hai de cac buoc sau chi con mot ma khoa.
        long secondId = getJson("/api/v1/auth/passkeys", accessToken).get(0).get("id").asLong();
        assertTrue(secondId != passkeyId);
        mockMvc.perform(delete("/api/v1/auth/passkeys/" + secondId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }

    @Test
    @Order(6)
    void passkeyLoginIssuesSession() throws Exception {

        JsonNode data = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);
        String requestId = data.get("requestId").asText();
        String challenge = objectMapper.readTree(data.get("options").asText())
                .get("challenge").asText();

        JsonNode session = postJson(
                "/api/v1/auth/passkeys/login/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", requestId,
                        "credential", authenticator.assertionResponse(challenge, false)
                )),
                null,
                200
        );

        // Cung hinh dang voi dang nhap mat khau.
        assertFalse(session.get("accessToken").asText().isBlank());
        assertFalse(session.get("refreshToken").asText().isBlank());
        assertEquals("Bearer", session.get("tokenType").asText());
        assertEquals(900, session.get("expiresInSeconds").asLong());

        JsonNode me = getJson("/api/v1/auth/me", session.get("accessToken").asText());
        assertEquals(PHONE, me.get("phoneNumber").asText());

        JsonNode list = getJson("/api/v1/auth/passkeys", accessToken);
        assertFalse(list.get(0).get("lastUsedAt").isNull());
    }

    @Test
    @Order(7)
    void tamperedSignatureIsRejected() throws Exception {

        JsonNode data = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);
        String challenge = objectMapper.readTree(data.get("options").asText())
                .get("challenge").asText();

        postJson(
                "/api/v1/auth/passkeys/login/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", data.get("requestId").asText(),
                        "credential", authenticator.assertionResponse(challenge, true)
                )),
                null,
                401
        );
    }

    @Test
    @Order(8)
    void assertionForAnotherChallengeIsRejected() throws Exception {

        JsonNode first = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);
        JsonNode second = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);

        String firstChallenge = objectMapper.readTree(first.get("options").asText())
                .get("challenge").asText();

        // Ky challenge cua yeu cau 1 nhung nop cho yeu cau 2 (replay cheo).
        postJson(
                "/api/v1/auth/passkeys/login/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", second.get("requestId").asText(),
                        "credential", authenticator.assertionResponse(firstChallenge, false)
                )),
                null,
                401
        );
    }

    @Test
    @Order(9)
    void unknownRequestIdIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/passkeys/login/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", "khong-ton-tai",
                        "credential", "{}"
                )),
                null,
                400
        );
    }

    @Test
    @Order(10)
    void lockedAccountCannotLoginWithPasskey() throws Exception {

        setLocked(true);

        try {
            JsonNode data = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);
            String challenge = objectMapper.readTree(data.get("options").asText())
                    .get("challenge").asText();

            postJson(
                    "/api/v1/auth/passkeys/login/finish",
                    objectMapper.writeValueAsString(Map.of(
                            "requestId", data.get("requestId").asText(),
                            "credential", authenticator.assertionResponse(challenge, false)
                    )),
                    null,
                    403
            );
        } finally {
            setLocked(false);
        }
    }

    @Test
    @Order(11)
    void deletedPasskeyCannotLogin() throws Exception {

        mockMvc.perform(delete("/api/v1/auth/passkeys/" + passkeyId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        // Xoa lai: khong con.
        mockMvc.perform(delete("/api/v1/auth/passkeys/" + passkeyId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNotFound());

        JsonNode data = postJson("/api/v1/auth/passkeys/login/options", null, null, 200);
        String challenge = objectMapper.readTree(data.get("options").asText())
                .get("challenge").asText();

        postJson(
                "/api/v1/auth/passkeys/login/finish",
                objectMapper.writeValueAsString(Map.of(
                        "requestId", data.get("requestId").asText(),
                        "credential", authenticator.assertionResponse(challenge, false)
                )),
                null,
                401
        );
    }

    // ------------------------------------------------------------------

    private void setLocked(boolean locked) {
        User user = userRepository.findByPhoneNumber(PHONE).orElseThrow();
        user.setLocked(locked);
        userRepository.save(user);
    }

    private String login() throws Exception {
        return postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                null,
                200
        ).get("accessToken").asText();
    }

    private JsonNode postJson(
            String path,
            String body,
            String token,
            int expectedStatus
    ) throws Exception {

        MockHttpServletRequestBuilder request = post(path)
                .contentType(MediaType.APPLICATION_JSON);

        if (body != null) {
            request = request.content(body);
        }
        if (token != null) {
            request = request.header("Authorization", "Bearer " + token);
        }

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn();

        return readData(result);
    }

    private JsonNode getJson(String path, String token) throws Exception {
        MvcResult result = mockMvc.perform(
                        get(path).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return readData(result);
    }

    private JsonNode readData(MvcResult result) throws Exception {
        String content = result.getResponse().getContentAsString();
        if (content == null || content.isBlank()) {
            return objectMapper.createObjectNode();
        }
        return objectMapper.readTree(content).get("data");
    }

    private static String b64url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] b64urlDecode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    /**
     * Authenticator phan mem: khoa ES256, attestation "none", cac byte
     * authenticatorData va COSE ghep tay theo dac ta WebAuthn.
     */
    private static final class SoftAuthenticator {

        private final byte[] userHandle;
        private final byte[] credentialId = new byte[32];
        private final KeyPair keyPair;
        private long signCount = 0;

        SoftAuthenticator(byte[] userHandle) {
            try {
                this.userHandle = userHandle;
                new java.security.SecureRandom().nextBytes(credentialId);
                KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
                generator.initialize(new ECGenParameterSpec("secp256r1"));
                this.keyPair = generator.generateKeyPair();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        String registrationResponse(String challenge) {
            try {
                ByteArrayOutputStream authData = new ByteArrayOutputStream();
                authData.write(sha256(RP_ID.getBytes(StandardCharsets.UTF_8)));
                authData.write(0x45); // UP | UV | AT
                authData.write(new byte[]{0, 0, 0, 0}); // signCount = 0
                authData.write(new byte[16]); // aaguid
                authData.write(new byte[]{0, (byte) credentialId.length});
                authData.write(credentialId);
                authData.write(coseKey());

                byte[] auth = authData.toByteArray();

                // {"fmt":"none","attStmt":{},"authData":h'...'}
                ByteArrayOutputStream attestation = new ByteArrayOutputStream();
                attestation.write(0xa3);
                attestation.write(0x63);
                attestation.write("fmt".getBytes(StandardCharsets.US_ASCII));
                attestation.write(0x64);
                attestation.write("none".getBytes(StandardCharsets.US_ASCII));
                attestation.write(0x67);
                attestation.write("attStmt".getBytes(StandardCharsets.US_ASCII));
                attestation.write(0xa0);
                attestation.write(0x68);
                attestation.write("authData".getBytes(StandardCharsets.US_ASCII));
                attestation.write(0x58);
                attestation.write(auth.length);
                attestation.write(auth);

                String clientData = clientData("webauthn.create", challenge);

                return json(Map.of(
                        "id", b64url(credentialId),
                        "rawId", b64url(credentialId),
                        "type", "public-key",
                        "response", Map.of(
                                "attestationObject", b64url(attestation.toByteArray()),
                                "clientDataJSON", b64url(clientData.getBytes(StandardCharsets.UTF_8)),
                                "transports", java.util.List.of("internal", "hybrid")
                        ),
                        "clientExtensionResults", Map.of()
                ));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        String assertionResponse(String challenge, boolean tamper) {
            try {
                signCount++;

                ByteArrayOutputStream authData = new ByteArrayOutputStream();
                authData.write(sha256(RP_ID.getBytes(StandardCharsets.UTF_8)));
                authData.write(0x05); // UP | UV
                authData.write(new byte[]{
                        (byte) (signCount >> 24), (byte) (signCount >> 16),
                        (byte) (signCount >> 8), (byte) signCount
                });
                byte[] auth = authData.toByteArray();

                byte[] clientDataBytes = clientData("webauthn.get", challenge)
                        .getBytes(StandardCharsets.UTF_8);

                ByteArrayOutputStream signed = new ByteArrayOutputStream();
                signed.write(auth);
                signed.write(sha256(clientDataBytes));

                Signature signature = Signature.getInstance("SHA256withECDSA");
                signature.initSign(keyPair.getPrivate());
                signature.update(signed.toByteArray());
                byte[] sig = signature.sign();

                if (tamper) {
                    sig[sig.length - 1] ^= 0x01;
                }

                return json(Map.of(
                        "id", b64url(credentialId),
                        "rawId", b64url(credentialId),
                        "type", "public-key",
                        "response", Map.of(
                                "authenticatorData", b64url(auth),
                                "clientDataJSON", b64url(clientDataBytes),
                                "signature", b64url(sig),
                                "userHandle", b64url(userHandle)
                        ),
                        "clientExtensionResults", Map.of()
                ));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        }

        private String clientData(String type, String challenge) {
            return "{\"type\":\"" + type + "\",\"challenge\":\"" + challenge
                    + "\",\"origin\":\"" + ANDROID_ORIGIN + "\"}";
        }

        /** COSE_Key EC2 / ES256 / P-256: {1:2, 3:-7, -1:1, -2:x, -3:y}. */
        private byte[] coseKey() throws Exception {
            ECPublicKey publicKey = (ECPublicKey) keyPair.getPublic();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            out.write(new byte[]{(byte) 0xa5, 0x01, 0x02, 0x03, 0x26, 0x20, 0x01});
            out.write(new byte[]{0x21, 0x58, 0x20});
            out.write(fixed32(publicKey.getW().getAffineX()));
            out.write(new byte[]{0x22, 0x58, 0x20});
            out.write(fixed32(publicKey.getW().getAffineY()));
            return out.toByteArray();
        }

        private static byte[] fixed32(BigInteger value) {
            byte[] raw = value.toByteArray();
            byte[] out = new byte[32];
            int length = Math.min(raw.length, 32);
            System.arraycopy(raw, raw.length - length, out, 32 - length, length);
            return out;
        }

        private static byte[] sha256(byte[] data) throws Exception {
            return MessageDigest.getInstance("SHA-256").digest(data);
        }

        private static String json(Map<String, Object> value) throws Exception {
            return new ObjectMapper().writeValueAsString(value);
        }
    }
}
