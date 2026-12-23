package com.example.demo;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.service.google.GoogleTokenVerifier;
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
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu tich hop luong dang nhap Google (Flow A - Credential Manager).
 *
 * GoogleTokenVerifier duoc thay bang mock: test khong goi Internet va
 * khong phu thuoc khoa that cua Google. Phan xac minh chu ky that duoc
 * kiem tra rieng trong GoogleTokenVerifierTest.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@TestPropertySource(properties = {
        // DB rieng cho lop test nay: hai lop test dung chung mot CSDL
        // in-memory se xoa du lieu cua nhau khi context thay doi.
        "spring.datasource.url=jdbc:h2:mem:studyy_google_test"
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"
})
class GoogleAuthIntegrationTest {

    private static final String PHONE = "0987654321";

    /** So dien thoai da bi tai khoan khac (dang ky thuong) chiem. */
    private static final String TAKEN_PHONE = "0900000002";
    private static final String TAKEN_PHONE_PASSWORD = "MatKhau123";
    private static final String TAKEN_EMAIL = "chi.le@example.com";

    private static final String SUB = "google-sub-1001";
    private static final String OTHER_SUB = "google-sub-2002";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    @MockitoBean
    private GoogleTokenVerifier googleTokenVerifier;

    private static String linkToken;
    private static String totpSecret;
    private static String accessToken;
    private static String email;

    @Test
    @Order(1)
    void newGoogleUserMustLinkPhone() throws Exception {

        email = "an.nguyen@gmail.com";

        when(googleTokenVerifier.verify("valid-token")).thenReturn(
                new GoogleTokenVerifier.GoogleIdentity(
                        SUB,
                        email,
                        true,
                        "An",
                        "Nguyen",
                        "https://lh3.googleusercontent.com/a/an"
                )
        );

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "valid-token"}
                """,
                200
        );

        assertTrue(data.get("onboardingRequired").asBoolean());
        assertEquals("PHONE", data.get("nextStep").asText());
        assertTrue(data.get("session").isNull());
        assertTrue(data.get("account").get("phoneNumber").isNull());

        linkToken = data.get("linkToken").asText();
        assertTrue(linkToken.split("\\.").length == 3);
        assertEquals(900, data.get("linkTokenExpiresInSeconds").asLong());

        JsonNode account = data.get("account");
        assertEquals(email, account.get("email").asText());
        assertTrue(account.get("phoneNumber").isNull());
    }

    @Test
    @Order(2)
    void phoneLinkRejectsTakenPhoneNumber() throws Exception {

        // Tao mot tai khoan dang ky thuong chiem so dien thoai truoc.
        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Le",
                  "firstName": "Chi",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(
                        TAKEN_PHONE,
                        TAKEN_EMAIL,
                        TAKEN_PHONE_PASSWORD,
                        TAKEN_PHONE_PASSWORD
                ),
                201
        );

        postJson(
                "/api/v1/auth/oauth/google/phone",
                """
                {"linkToken": "%s", "phoneNumber": "%s"}
                """.formatted(linkToken, TAKEN_PHONE),
                400
        );
    }

    @Test
    @Order(3)
    void phoneLinkRejectsBadToken() throws Exception {

        postJson(
                "/api/v1/auth/oauth/google/phone",
                """
                {"linkToken": "khong-phai-jwt", "phoneNumber": "%s"}
                """.formatted(PHONE),
                401
        );
    }

    @Test
    @Order(4)
    void phoneLinkReturnsTotpSetup() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google/phone",
                """
                {"linkToken": "%s", "phoneNumber": "%s", "lastName": "Nguyen", "firstName": "An"}
                """.formatted(linkToken, PHONE),
                201
        );

        assertEquals(PHONE, data.get("phoneNumber").asText());

        JsonNode totp = data.get("totp");
        assertNotNull(totp);

        totpSecret = totp.get("secret").asText();
        assertTrue(totpSecret.matches("[A-Z2-7]{32}"));
        assertTrue(
                totp.get("otpauthUri").asText()
                        .startsWith("otpauth://totp/StudyY-Test:")
        );
        assertEquals(PHONE, totp.get("phoneNumber").asText());
    }

    @Test
    @Order(5)
    void wrongTotpCodeDoesNotActivateAccount() throws Exception {

        postJson(
                "/api/v1/auth/oauth/google/phone/confirm",
                """
                {"linkToken": "%s", "code": "000000"}
                """.formatted(linkToken),
                400
        );

        // Sai ma thi chua duoc cap phien va chua kich hoat.
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(6)
    void correctTotpCodeActivatesAccountAndIssuesSession()
            throws Exception {

        String code = codeFor(totpSecret);

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google/phone/confirm",
                """
                {"linkToken": "%s", "code": "%s"}
                """.formatted(linkToken, code),
                200
        );

        assertTrue(data.get("totpEnabled").asBoolean());
        assertTrue(data.get("phoneVerified").asBoolean());
        assertEquals(10, data.get("recoveryCodes").size());

        JsonNode session = data.get("session");
        accessToken = session.get("accessToken").asText();
        assertNotNull(session.get("refreshToken").asText());
        assertEquals("Bearer", session.get("tokenType").asText());
        assertEquals(900, session.get("expiresInSeconds").asLong());
    }

    @Test
    @Order(7)
    void sessionFromGoogleRegistrationReadsProfile() throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = readData(result);

        assertEquals(PHONE, data.get("phoneNumber").asText());
        assertTrue(data.get("phoneVerified").asBoolean());
        assertTrue(data.get("totpEnabled").asBoolean());
        // Tai khoan Google khong co mat khau: app phai biet de hien
        // "Dat mat khau" thay vi "Doi mat khau".
        assertFalse(data.get("hasPassword").asBoolean());
        assertEquals(email, data.get("email").asText());
    }

    @Test
    @Order(12)
    void resumeTotpReturnsUsableSecretBeforeActivation() throws Exception {

        // Tai khoan thu 2 (da co so dien thoai nhung chua quet QR).
        when(googleTokenVerifier.verify("resume-token")).thenReturn(
                new GoogleTokenVerifier.GoogleIdentity(
                        "google-sub-3003",
                        "chi.le@gmail.com",
                        true,
                        "Chi",
                        "Le",
                        null
                )
        );

        JsonNode login = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "resume-token"}
                """,
                200
        );

        assertEquals("PHONE", login.get("nextStep").asText());
        String resumeToken = login.get("linkToken").asText();

        // Buoc 2: gan so dien thoai.
        postJson(
                "/api/v1/auth/oauth/google/phone",
                """
                {"linkToken": "%s", "phoneNumber": "0933334444"}
                """.formatted(resumeToken),
                201
        );

        // Nguoi dung thoat app, mo lai: dang nhap Google lan nua tra ve
        // nextStep = TOTP (da co so dien thoai, chua kich hoat).
        JsonNode again = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "resume-token"}
                """,
                200
        );

        assertEquals("TOTP", again.get("nextStep").asText());

        String newLinkToken = again.get("linkToken").asText();

        // Xin lai QR: tra ve secret moi, van chua co phien.
        JsonNode resumed = postJson(
                "/api/v1/auth/oauth/google/phone/resume",
                """
                {"linkToken": "%s"}
                """.formatted(newLinkToken),
                200
        );

        assertEquals("0933334444", resumed.get("phoneNumber").asText());
        String resumedSecret = resumed.get("totp").get("secret").asText();
        assertTrue(resumedSecret.matches("[A-Z2-7]{32}"));

        // Va secret do phai dung duoc de kich hoat tai khoan.
        JsonNode activated = postJson(
                "/api/v1/auth/oauth/google/phone/confirm",
                """
                {"linkToken": "%s", "code": "%s"}
                """.formatted(newLinkToken, codeFor(resumedSecret)),
                200
        );

        assertEquals(10, activated.get("recoveryCodes").size());
        assertFalse(activated.get("session").get("accessToken").asText().isBlank());
    }

    @Test
    @Order(8)
    void secondGoogleLoginIssuesSessionDirectly() throws Exception {

        when(googleTokenVerifier.verify("valid-token")).thenReturn(
                new GoogleTokenVerifier.GoogleIdentity(
                        SUB,
                        email,
                        true,
                        "An",
                        "Nguyen",
                        "https://lh3.googleusercontent.com/a/an"
                )
        );

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "valid-token"}
                """,
                200
        );

        assertFalse(data.get("onboardingRequired").asBoolean());
        assertEquals("DONE", data.get("nextStep").asText());
        assertTrue(data.get("linkToken").isNull());

        JsonNode session = data.get("session");
        assertNotNull(session);
        assertFalse(session.get("accessToken").asText().isBlank());
        assertEquals(PHONE, data.get("account").get("phoneNumber").asText());
    }

    @Test
    @Order(9)
    void googleAccountHasNoPasswordLogin() throws Exception {

        // password_hash = NULL: khong duoc phep dang nhap bang mat khau,
        // nhung cung khong duoc lam sap server (khong phai loi 500).
        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "BatKyMatKhau123"}
                """.formatted(PHONE),
                401
        );
    }

    @Test
    @Order(10)
    void invalidGoogleTokenIsRejected() throws Exception {

        when(googleTokenVerifier.verify(anyString()))
                .thenThrow(new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        "Mã đăng nhập Google không hợp lệ hoặc đã hết hạn"
                ));

        postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "token-gia-mao"}
                """,
                401
        );
    }

    @Test
    @Order(11)
    void secondGoogleAccountCannotStealLinkedPhone() throws Exception {

        when(googleTokenVerifier.verify("other-token")).thenReturn(
                new GoogleTokenVerifier.GoogleIdentity(
                        OTHER_SUB,
                        "binh.tran@gmail.com",
                        true,
                        "Binh",
                        "Tran",
                        null
                )
        );

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "other-token"}
                """,
                200
        );

        assertTrue(data.get("onboardingRequired").asBoolean());
        String otherLinkToken = data.get("linkToken").asText();

        postJson(
                "/api/v1/auth/oauth/google/phone",
                """
                {"linkToken": "%s", "phoneNumber": "%s"}
                """.formatted(otherLinkToken, PHONE),
                400
        );
    }

    @Test
    @Order(13)
    void verifiedGoogleEmailLinksExistingPasswordAccountAndLogsInDirectly()
            throws Exception {

        // Email nay da thuoc tai khoan dang ky bang so dien thoai. Email Google
        // da duoc verifier xac nhan nen lien ket vao user hien co va cap phien
        // ngay, khong bat nguoi dung nhap lai mat khau.
        when(googleTokenVerifier.verify("taken-email-token")).thenReturn(
                new GoogleTokenVerifier.GoogleIdentity(
                        "google-sub-9009",
                        TAKEN_EMAIL,
                        true,
                        "Chi",
                        "Le",
                        null
                )
        );

        JsonNode data = postJson(
                "/api/v1/auth/oauth/google",
                """
                {"idToken": "taken-email-token"}
                """,
                200
        );

        assertFalse(data.get("onboardingRequired").asBoolean());
        assertEquals("DONE", data.get("nextStep").asText());
        assertNotNull(data.get("session"));
        assertFalse(data.get("session").get("accessToken").asText().isBlank());
        assertEquals(TAKEN_EMAIL, data.get("account").get("email").asText());
    }

    // ------------------------------------------------------------------

    private String codeFor(String secret) {
        return totpService.generateCodeForStep(
                secret,
                totpService.currentTimeStep()
        );
    }

    private JsonNode postJson(
            String path,
            String body,
            int expectedStatus
    ) throws Exception {

        MvcResult result = mockMvc.perform(
                        post(path)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().is(expectedStatus))
                .andReturn();

        String content = result.getResponse().getContentAsString();

        if (content == null || content.isBlank()) {
            return objectMapper.createObjectNode();
        }

        return readData(result);
    }

    private JsonNode readData(MvcResult result) throws Exception {

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return root.get("data");
    }
}
