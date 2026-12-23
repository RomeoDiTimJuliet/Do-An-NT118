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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu tich hop trang quan tri: dang nhap, phan quyen,
 * khoa / mo khoa, thu hoi phien, dat lai TOTP, xoa tai khoan,
 * nhat ky thao tac.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AdminApiIntegrationTest {

    private static final String ADMIN_USER = "admin";
    private static final String ADMIN_PASSWORD = "AdminTest123!";

    private static final String PHONE = "0987654321";
    private static final String PASSWORD = "MatKhau123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private static String adminToken;
    private static String userToken;
    private static String userRefreshToken;
    private static Long userId;

    // ==================================================================
    // 1. Xac thuc quan tri
    // ==================================================================

    @Test
    @Order(1)
    void wrongPasswordIsRejected() throws Exception {

        postJson(
                "/api/v1/admin/auth/login",
                """
                {"username": "%s", "password": "sai-mat-khau"}
                """.formatted(ADMIN_USER),
                401
        );
    }

    @Test
    @Order(2)
    void loginReturnsAdminToken() throws Exception {

        JsonNode data = postJson(
                "/api/v1/admin/auth/login",
                """
                {"username": "%s", "password": "%s"}
                """.formatted(ADMIN_USER, ADMIN_PASSWORD),
                200
        );

        adminToken = data.get("accessToken").asText();

        assertEquals(ADMIN_USER, data.get("username").asText());
        assertEquals("Bearer", data.get("tokenType").asText());
        assertTrue(data.get("expiresInSeconds").asLong() >= 3600);
        assertFalse(adminToken.isBlank());
    }

    @Test
    @Order(3)
    void adminApiRequiresToken() throws Exception {

        mockMvc.perform(get("/api/v1/admin/stats"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer khong-phai-jwt"))
                .andExpect(status().isUnauthorized());
    }

    // ==================================================================
    // 2. Du lieu nen: tao mot nguoi dung da xac minh
    // ==================================================================

    @Test
    @Order(4)
    void userTokenCannotCallAdminApi() throws Exception {

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Vo",
                  "firstName": "Em",
                  "phoneNumber": "%s",
                  "email": "vo.em@example.com",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, PASSWORD, PASSWORD),
                201
        );

        userId = register.get("userId").asLong();

        String secret = register.get("totp").get("secret").asText();

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(PHONE, codeFor(secret)),
                200
        );

        userToken = loginAsUser(PHONE, PASSWORD);

        // Token nguoi dung (type=access) khong duoc dung cho API quan tri
        mockMvc.perform(get("/api/v1/admin/stats")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    // ==================================================================
    // 3. Doc du lieu
    // ==================================================================

    @Test
    @Order(5)
    void statsAreReturned() throws Exception {

        JsonNode data = getData("/api/v1/admin/stats", 200);

        assertTrue(data.get("totalUsers").asLong() >= 1);
        assertTrue(data.get("verifiedUsers").asLong() >= 1);
        assertTrue(data.get("totalUsers").asLong()
                >= data.get("lockedUsers").asLong());
    }

    @Test
    @Order(6)
    void userListSupportsSearchAndStatusFilter() throws Exception {

        JsonNode data = getData(
                "/api/v1/admin/users?q=" + PHONE + "&status=verified&page=0&size=10",
                200
        );

        assertEquals(1, data.get("totalElements").asLong());

        JsonNode first = data.get("content").get(0);

        assertEquals(PHONE, first.get("phoneNumber").asText());
        assertTrue(first.get("phoneVerified").asBoolean());
        assertEquals("Vo Em", first.get("fullName").asText());

        // Tim khong thay -> danh sach rong, khong loi
        JsonNode empty = getData(
                "/api/v1/admin/users?q=0000000000",
                200
        );

        assertEquals(0, empty.get("totalElements").asLong());
    }

    @Test
    @Order(7)
    void userDetailContainsSecurityInfo() throws Exception {

        JsonNode data = getData(
                "/api/v1/admin/users/" + userId,
                200
        );

        assertEquals(PHONE, data.get("phoneNumber").asText());
        assertTrue(data.get("totpEnabled").asBoolean());
        assertTrue(data.get("recoveryCodesLeft").asLong() > 0);
        assertFalse(data.get("locked").asBoolean());
    }

    @Test
    @Order(8)
    void unknownUserReturns404() throws Exception {

        getData("/api/v1/admin/users/999999", 404);
    }

    // ==================================================================
    // 4. Khoa / mo khoa
    // ==================================================================

    @Test
    @Order(9)
    void lockUserBlocksLoginAndRevokesSessions() throws Exception {

        postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/lock",
                """
                {"reason": "Vi phạm điều khoản"}
                """,
                200
        );

        // Dang nhap bi chan
        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                403
        );

        // Phien cu da bi thu hoi
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());

        // Lam moi token cua nguoi bi khoa phai bao "bi khoa" (403), khong phai "het han" (401),
        // de app hien man hinh bi khoa thay vi chi dua ve man dang nhap.
        postJson(
                "/api/v1/auth/refresh",
                """
                {"refreshToken": "%s"}
                """.formatted(userRefreshToken),
                403
        );

        JsonNode detail = getData("/api/v1/admin/users/" + userId, 200);

        assertTrue(detail.get("locked").asBoolean());
        assertEquals("Vi phạm điều khoản",
                detail.get("lockedReason").asText());
        assertEquals(0, detail.get("activeSessions").asLong());
    }

    @Test
    @Order(10)
    void unlockUserAllowsLoginAgain() throws Exception {

        postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/unlock",
                "{}",
                200
        );

        userToken = loginAsUser(PHONE, PASSWORD);

        JsonNode detail = getData("/api/v1/admin/users/" + userId, 200);

        assertFalse(detail.get("locked").asBoolean());
    }

    @Test
    @Order(11)
    void revokeSessionsInvalidatesAccessToken() throws Exception {

        postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/sessions/revoke",
                "{}",
                200
        );

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(12)
    void resetTotpClearsSecretAndRecoveryCodes() throws Exception {

        JsonNode result = postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/totp/reset",
                "{}",
                200
        );

        assertEquals("TOTP_RESET", result.get("action").asText());

        JsonNode detail = getData("/api/v1/admin/users/" + userId, 200);

        assertFalse(detail.get("totpEnabled").asBoolean());
        assertEquals(0, detail.get("recoveryCodesLeft").asLong());
    }

    // ==================================================================
    // 5. Nhat ky
    // ==================================================================

    @Test
    @Order(13)
    void auditLogRecordsActions() throws Exception {

        JsonNode data = getData("/api/v1/admin/audit?page=0&size=50", 200);

        assertTrue(data.get("totalElements").asLong() >= 3);

        boolean hasLock = false;
        boolean hasReset = false;

        for (JsonNode entry : data.get("content")) {
            String action = entry.get("action").asText();

            if ("USER_LOCKED".equals(action)) {
                hasLock = true;
                assertEquals("Khóa tài khoản",
                        entry.get("actionLabel").asText());
                assertEquals(PHONE, entry.get("targetPhone").asText());
            }

            if ("TOTP_RESET".equals(action)) {
                hasReset = true;
            }
        }

        assertTrue(hasLock, "Phai co ban ghi USER_LOCKED");
        assertTrue(hasReset, "Phai co ban ghi TOTP_RESET");
    }

    // ==================================================================
    // 6. Xoa tai khoan
    // ==================================================================

    @Test
    @Order(14)
    void deleteRequiresMatchingPhoneNumber() throws Exception {

        postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/delete",
                """
                {"confirmPhoneNumber": "0900000000"}
                """,
                400
        );
    }

    @Test
    @Order(15)
    void deleteRemovesAccount() throws Exception {

        postJsonWithAdminToken(
                "/api/v1/admin/users/" + userId + "/delete",
                """
                {"confirmPhoneNumber": "%s"}
                """.formatted(PHONE),
                200
        );

        postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                401
        );

        getData("/api/v1/admin/users/" + userId, 404);
    }

    // ==================================================================
    // 7. Giao dien + health + chong brute-force
    // ==================================================================

    @Test
    @Order(16)
    void adminUiAndHealthArePublic() throws Exception {

        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());

        // "/" va "/admin/" chuyen huong vao index.html
        MvcResult root = mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("/admin/index.html", root.getResponse().getForwardedUrl());

        MvcResult admin = mockMvc.perform(get("/admin/"))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals("/admin/index.html", admin.getResponse().getForwardedUrl());

        // File tinh phai duoc phuc vu cong khai
        MvcResult index = mockMvc.perform(get("/admin/index.html"))
                .andExpect(status().isOk())
                .andReturn();

        assertTrue(index.getResponse().getContentAsString()
                .toLowerCase()
                .contains("<html"));
    }

    @Test
    @Order(17)
    void loginIsThrottledAfterFiveFailures() throws Exception {

        for (int i = 0; i < 5; i++) {
            postJson(
                    "/api/v1/admin/auth/login",
                    """
                    {"username": "%s", "password": "sai-lan-%d"}
                    """.formatted(ADMIN_USER, i),
                    401
            );
        }

        // Lan thu 6 trong cung cua so 5 phut -> 429
        postJson(
                "/api/v1/admin/auth/login",
                """
                {"username": "%s", "password": "sai-lan-cuoi"}
                """.formatted(ADMIN_USER),
                429
        );
    }

    // ==================================================================
    // Helpers
    // ==================================================================

    private String codeFor(String secret) {
        return totpService.generateCodeForStep(
                secret,
                totpService.currentTimeStep()
        );
    }

    private String loginAsUser(String phone, String password)
            throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(phone, password),
                200
        );

        userRefreshToken = data.get("refreshToken").asText();
        return data.get("accessToken").asText();
    }

    private JsonNode getData(String path, int expectedStatus)
            throws Exception {

        MvcResult result = mockMvc.perform(
                        get(path)
                                .header("Authorization",
                                        "Bearer " + adminToken)
                )
                .andExpect(status().is(expectedStatus))
                .andReturn();

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return root.has("data") && !root.get("data").isNull()
                ? root.get("data")
                : root;
    }

    private JsonNode postJson(
            String path,
            String body,
            int expectedStatus
    ) throws Exception {

        return postJson(path, body, expectedStatus, null);
    }

    private JsonNode postJsonWithAdminToken(
            String path,
            String body,
            int expectedStatus
    ) throws Exception {

        return postJson(path, body, expectedStatus, adminToken);
    }

    private JsonNode postJson(
            String path,
            String body,
            int expectedStatus,
            String token
    ) throws Exception {

        var request = post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);

        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }

        MvcResult result = mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn();

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        assertNotNull(root);

        return root.has("data") && !root.get("data").isNull()
                ? root.get("data")
                : root;
    }
}
