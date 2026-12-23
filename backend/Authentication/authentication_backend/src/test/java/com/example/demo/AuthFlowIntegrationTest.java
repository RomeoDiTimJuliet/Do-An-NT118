package com.example.demo;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu tich hop toan bo luong xac thuc tren H2 in-memory.
 * Chay bang: mvn test
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthFlowIntegrationTest {

    private static final String PHONE = "0912345678";
    private static final String PASSWORD = "MatKhau123";
    private static final String EMAIL = "an.nguyen@example.com";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private static String accessToken;
    private static String refreshToken;
    private static String totpSecret;
    private static String recoveryCode;

    @Test
    @Order(1)
    void registerReturnsTotpSetupInfo() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Nguyen",
                  "firstName": "An",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, EMAIL, PASSWORD, PASSWORD),
                201
        );

        assertEquals(PHONE, data.get("phoneNumber").asText());
        assertEquals(EMAIL, data.get("email").asText());
        assertFalse(data.get("phoneVerified").asBoolean());
        assertTrue(data.get("verificationRequired").asBoolean());

        totpSecret = data.get("totp").get("secret").asText();
        assertTrue(totpSecret.matches("[A-Z2-7]{32}"));
        assertTrue(
                data.get("totp").get("otpauthUri").asText()
                        .startsWith("otpauth://totp/StudyY-Test:")
        );
    }

    @Test
    @Order(2)
    void loginBeforeVerificationIsForbidden() throws Exception {

        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                403
        );
    }

    @Test
    @Order(3)
    void duplicatePhoneIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Binh",
                  "phoneNumber": "%s",
                  "email": "binh.tran@example.com",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, PASSWORD, PASSWORD),
                400
        );
    }

    @Test
    @Order(3)
    void duplicateEmailIsRejectedRegardlessOfCase() throws Exception {

        // Email da dung o buoc dang ky dau tien, chi doi hoa/thuong
        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Binh",
                  "phoneNumber": "0905550001",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(EMAIL.toUpperCase(), PASSWORD, PASSWORD),
                400
        );
    }

    @Test
    @Order(3)
    void registerWithoutEmailIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Binh",
                  "phoneNumber": "0905550002",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PASSWORD, PASSWORD),
                400
        );
    }

    @Test
    @Order(3)
    void registerWithMalformedEmailIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Binh",
                  "phoneNumber": "0905550003",
                  "email": "khong-phai-email",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PASSWORD, PASSWORD),
                400
        );
    }

    @Test
    @Order(4)
    void wrongTotpCodeIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "000000"}
                """.formatted(PHONE),
                400
        );
    }

    @Test
    @Order(5)
    void confirmTotpVerifiesAccountAndIssuesRecoveryCodes()
            throws Exception {

        String code = currentCode();

        JsonNode data = postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(PHONE, code),
                200
        );

        assertTrue(data.get("totpEnabled").asBoolean());
        assertTrue(data.get("phoneVerified").asBoolean());

        JsonNode codes = data.get("recoveryCodes");
        assertEquals(10, codes.size());

        recoveryCode = codes.get(0).asText();
        assertTrue(recoveryCode.matches("[A-Z2-9]{5}-[A-Z2-9]{5}"));
    }

    @Test
    @Order(6)
    void loginSucceedsAfterVerification() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                200
        );

        accessToken = data.get("accessToken").asText();
        refreshToken = data.get("refreshToken").asText();

        assertEquals("Bearer", data.get("tokenType").asText());
        assertEquals(900, data.get("expiresInSeconds").asLong());
        assertFalse(accessToken.isBlank());
        assertFalse(refreshToken.isBlank());
    }

    @Test
    @Order(7)
    void profileRequiresTokenAndReturnsUserData() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());

        MvcResult result = mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isOk())
                .andReturn();

        JsonNode data = readData(result);

        assertEquals(PHONE, data.get("phoneNumber").asText());
        assertEquals(EMAIL, data.get("email").asText());
        assertEquals("An", data.get("firstName").asText());
        assertTrue(data.get("totpEnabled").asBoolean());
    }

    @Test
    @Order(7)
    void loginWithEmailWorksAndIsCaseInsensitive() throws Exception {

        // Email da luu o dang chu thuong; nguoi dung go hoa/thuong lan lon
        JsonNode data = postJson(
                "/api/v1/auth/login",
                """
                {"email": "%s", "password": "%s"}
                """.formatted(EMAIL.toUpperCase(), PASSWORD),
                200
        );

        assertFalse(data.get("accessToken").asText().isBlank());
        assertFalse(data.get("refreshToken").asText().isBlank());
    }

    @Test
    @Order(7)
    void loginWithWrongPasswordForEmailIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/login",
                """
                {"email": "%s", "password": "SaiMatKhau123"}
                """.formatted(EMAIL),
                401
        );
    }

    @Test
    @Order(7)
    void loginWithoutIdentifierIsRejected() throws Exception {

        postJson(
                "/api/v1/auth/login",
                """
                {"password": "%s"}
                """.formatted(PASSWORD),
                400
        );
    }

    @Test
    @Order(8)
    void refreshRotatesTokenAndInvalidatesOldOne() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/refresh",
                """
                {"refreshToken": "%s"}
                """.formatted(refreshToken),
                200
        );

        String newRefreshToken = data.get("refreshToken").asText();

        assertFalse(newRefreshToken.equals(refreshToken));

        // Token cu da bi thu hoi -> 401
        postJson(
                "/api/v1/auth/refresh",
                """
                {"refreshToken": "%s"}
                """.formatted(refreshToken),
                401
        );

        refreshToken = newRefreshToken;
        accessToken = data.get("accessToken").asText();
    }

    @Test
    @Order(9)
    void forgotPasswordDoesNotRevealWhetherAccountExists()
            throws Exception {

        postJson(
                "/api/v1/auth/password/forgot",
                """
                {"phoneNumber": "0987654321"}
                """,
                200
        );

        postJson(
                "/api/v1/auth/password/forgot",
                """
                {"phoneNumber": "%s"}
                """.formatted(PHONE),
                200
        );
    }

    @Test
    @Order(10)
    void resetPasswordWithRecoveryCodeRevokesOldSessions()
            throws Exception {

        String newPassword = "MatKhauMoi456";

        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "%s",
                  "confirmPassword": "%s"
                }
                """.formatted(PHONE, recoveryCode, newPassword, newPassword),
                200
        );

        // Session cu bi thu hoi -> access token cu khong dung duoc nua
        mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isUnauthorized());

        // Mat khau cu khong con hieu luc
        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                401
        );

        // Mat khau moi dang nhap duoc
        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, newPassword),
                200
        );
    }

    @Test
    @Order(11)
    void recoveryCodeCannotBeReused() throws Exception {

        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "MatKhauKhac789",
                  "confirmPassword": "MatKhauKhac789"
                }
                """.formatted(PHONE, recoveryCode),
                400
        );
    }

    @Test
    @Order(12)
    void resetWithTotpCodeWorksOnceThenIsReplayProtected()
            throws Exception {

        String code = currentCode();

        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "MatKhauTotp789",
                  "confirmPassword": "MatKhauTotp789"
                }
                """.formatted(PHONE, code),
                200
        );

        // Cung mot ma trong cung cua so 30s -> bi coi la replay
        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "MatKhauTotp999",
                  "confirmPassword": "MatKhauTotp999"
                }
                """.formatted(PHONE, code),
                400
        );
    }

    @Test
    @Order(13)
    void changePasswordRequiresCurrentPassword() throws Exception {

        String token = login("MatKhauTotp789");

        // Sai mat khau hien tai
        mockMvc.perform(
                        post("/api/v1/auth/password/change")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "currentPassword": "SaiMatKhau",
                                          "newPassword": "MatKhauMoi123",
                                          "confirmPassword": "MatKhauMoi123"
                                        }
                                        """)
                )
                .andExpect(status().isBadRequest());

        // Dung mat khau hien tai
        mockMvc.perform(
                        post("/api/v1/auth/password/change")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {
                                          "currentPassword": "MatKhauTotp789",
                                          "newPassword": "MatKhauMoi123",
                                          "confirmPassword": "MatKhauMoi123"
                                        }
                                        """)
                )
                .andExpect(status().isOk());

        login("MatKhauMoi123");
    }

    @Test
    @Order(14)
    void logoutRevokesRefreshToken() throws Exception {

        String token = login("MatKhauMoi123");

        MvcResult loginResult = mockMvc.perform(
                        post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"phoneNumber": "%s", "password": "MatKhauMoi123"}
                                        """.formatted(PHONE))
                )
                .andExpect(status().isOk())
                .andReturn();

        String rt = readData(loginResult).get("refreshToken").asText();

        mockMvc.perform(
                        post("/api/v1/auth/logout")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"refreshToken": "%s"}
                                        """.formatted(rt))
                )
                .andExpect(status().isOk());

        // Refresh sau khi logout -> 401
        mockMvc.perform(
                        post("/api/v1/auth/refresh")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"refreshToken": "%s"}
                                        """.formatted(rt))
                )
                .andExpect(status().isUnauthorized());

        assertNotNull(token);
    }

    @Test
    @Order(15)
    void totpSetupIsRejectedWhenAlreadyEnabled() throws Exception {

        postJson(
                "/api/v1/auth/totp/setup",
                """
                {"phoneNumber": "%s", "password": "MatKhauMoi123"}
                """.formatted(PHONE),
                409
        );
    }

    @Test
    @Order(16)
    void validationRejectsBadPhoneAndShortPassword() throws Exception {

        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Le",
                  "firstName": "Chi",
                  "phoneNumber": "12345",
                  "email": "chi.le@example.com",
                  "password": "abc",
                  "confirmPassword": "abc",
                  "acceptedTerms": true
                }
                """,
                400
        );

        postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Le",
                  "firstName": "Chi",
                  "phoneNumber": "0934567890",
                  "email": "chi.le@example.com",
                  "password": "MatKhau123",
                  "confirmPassword": "MatKhau123",
                  "acceptedTerms": false
                }
                """,
                400
        );
    }

    @Test
    @Order(17)
    void deleteAccountRemovesUser() throws Exception {

        String phone = "0934567890";

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Le",
                  "firstName": "Chi",
                  "phoneNumber": "%s",
                  "email": "chi.le@example.com",
                  "password": "MatKhau123",
                  "confirmPassword": "MatKhau123",
                  "acceptedTerms": true
                }
                """.formatted(phone),
                201
        );

        String secret = register.get("totp").get("secret").asText();

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(phone, codeFor(secret)),
                200
        );

        String token = loginAs(phone, "MatKhau123");

        mockMvc.perform(
                        delete("/api/v1/users/me")
                                .header("Authorization", "Bearer " + token)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"password": "MatKhau123"}
                                        """)
                )
                .andExpect(status().isOk());

        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "MatKhau123"}
                """.formatted(phone),
                401
        );
    }

    // ------------------------------------------------------------------

    /** Same-password rejection must not burn the recovery code. */
    @Test
    @Order(18)
    void samePasswordResetDoesNotConsumeRecoveryCode() throws Exception {

        String phone = "0945678901";
        String password = "MatKhau123";

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Pham",
                  "firstName": "Dung",
                  "phoneNumber": "%s",
                  "email": "dung.pham@example.com",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(phone, password, password),
                201
        );

        String secret = register.get("totp").get("secret").asText();

        JsonNode confirm = postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(phone, codeFor(secret)),
                200
        );

        String code = confirm.get("recoveryCodes").get(0).asText();

        // Mat khau moi trung mat khau cu -> 400 va khong duoc tieu ton ma
        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "%s",
                  "confirmPassword": "%s"
                }
                """.formatted(phone, code, password, password),
                400
        );

        // Van dung lai duoc chinh ma khoi phuc do
        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "MatKhauMoi456",
                  "confirmPassword": "MatKhauMoi456"
                }
                """.formatted(phone, code),
                200
        );

        // Sau khi dung thanh cong thi ma moi bi vo hieu
        postJson(
                "/api/v1/auth/password/reset",
                """
                {
                  "phoneNumber": "%s",
                  "code": "%s",
                  "newPassword": "MatKhauKhac789",
                  "confirmPassword": "MatKhauKhac789"
                }
                """.formatted(phone, code),
                400
        );
    }

    private String currentCode() {
        return totpService.generateCodeForStep(
                totpSecret,
                totpService.currentTimeStep()
        );
    }

    private String codeFor(String secret) {
        return totpService.generateCodeForStep(
                secret,
                totpService.currentTimeStep()
        );
    }

    private String login(String password) throws Exception {
        return loginAs(PHONE, password);
    }

    private String loginAs(String phone, String password) throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(phone, password),
                200
        );

        return data.get("accessToken").asText();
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

        JsonNode root = objectMapper.readTree(content);

        assertFalse(root.get("success").asBoolean()
                && expectedStatus >= 400);

        return root.has("data") && !root.get("data").isNull()
                ? root.get("data")
                : root;
    }

    private JsonNode readData(MvcResult result) throws Exception {

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return root.get("data");
    }
}