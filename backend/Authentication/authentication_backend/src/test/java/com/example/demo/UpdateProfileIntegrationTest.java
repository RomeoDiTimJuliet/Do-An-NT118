package com.example.demo;

import com.example.demo.service.totp.TotpService;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem thu tich hop {@code PUT /api/v1/users/me} (sua ho/ten cua chinh minh).
 *
 * <p>Dung so dien thoai rieng ({@value #PHONE}) de khong dung du lieu cua
 * cac lop test khac. Moi test deu gui ca hai truong nen thu tu chay khong
 * anh huong ket qua.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UpdateProfileIntegrationTest {

    /** So dien thoai rieng cho lop test nay. */
    private static final String PHONE = "0938777001";
    private static final String EMAIL = "update.profile@example.com";
    private static final String PASSWORD = "MatKhau123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private static boolean registered;
    private static String totpSecret;

    private String accessToken;

    @BeforeEach
    void setUp() throws Exception {

        if (!registered) {
            registerAndVerifyAccount();
            registered = true;
        }

        accessToken = login();
    }

    // ------------------------------------------------------------------
    // Test cases
    // ------------------------------------------------------------------

    @Test
    void updateProfileWithoutTokenIsUnauthorized() throws Exception {

        mockMvc.perform(
                        put("/api/v1/users/me")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"lastName": "Tran", "firstName": "Anh"}
                                        """)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateProfilePersistsNewNames() throws Exception {

        JsonNode data = putJson(
                """
                {"lastName": "Tran Van", "firstName": "Anh"}
                """,
                200
        );

        assertEquals("Tran Van", data.get("lastName").asText());
        assertEquals("Anh", data.get("firstName").asText());

        // Goi lai GET /auth/me de chung minh da ghi that vao DB,
        // khong chi la gia tri tra ve tu request.
        JsonNode saved = getMe();

        assertEquals("Tran Van", saved.get("lastName").asText());
        assertEquals("Anh", saved.get("firstName").asText());
        assertEquals(PHONE, saved.get("phoneNumber").asText());
    }

    @Test
    void updateProfileTrimsAndCollapsesWhitespace() throws Exception {

        JsonNode data = putJson(
                """
                {"lastName": "  Tr\u1ea7n   V\u0103n  ", "firstName": "  Anh  "}
                """,
                200
        );

        assertEquals("Tr\u1ea7n V\u0103n", data.get("lastName").asText());
        assertEquals("Anh", data.get("firstName").asText());

        JsonNode saved = getMe();

        assertEquals("Tr\u1ea7n V\u0103n", saved.get("lastName").asText());
        assertEquals("Anh", saved.get("firstName").asText());
    }

    @Test
    void updateProfileRejectsInvalidCharacters() throws Exception {

        // Chu so trong ten -> 400
        putJson(
                """
                {"lastName": "Tran", "firstName": "An123"}
                """,
                400
        );

        // The HTML / ky tu dac biet -> 400
        putJson(
                """
                {"lastName": "Tran", "firstName": "<script>"}
                """,
                400
        );

        // Khong duoc ghi gia tri sai vao DB
        JsonNode saved = getMe();

        assertFalse("An123".equals(saved.get("firstName").asText()));
        assertFalse("<script>".equals(saved.get("firstName").asText()));
    }

    @Test
    void updateProfileRejectsTooLongName() throws Exception {

        String tooLong = "A".repeat(101);

        putJson(
                """
                {"lastName": "Tran", "firstName": "%s"}
                """.formatted(tooLong),
                400
        );
    }

    @Test
    void updateProfileAcceptsEmptyNames() throws Exception {

        // Tai khoan Google co the chua co ten -> backend luu chuoi rong
        JsonNode data = putJson(
                """
                {"lastName": "", "firstName": ""}
                """,
                200
        );

        assertEquals("", data.get("lastName").asText());
        assertEquals("", data.get("firstName").asText());

        JsonNode saved = getMe();

        assertEquals("", saved.get("lastName").asText());
        assertEquals("", saved.get("firstName").asText());

        // Tra lai ten de cac test khac / lan chay sau khong bi anh huong
        putJson(
                """
                {"lastName": "Tran", "firstName": "Anh"}
                """,
                200
        );
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void registerAndVerifyAccount() throws Exception {

        JsonNode register = postJson(
                "/api/v1/auth/register",
                """
                {
                  "lastName": "Tran",
                  "firstName": "Anh",
                  "phoneNumber": "%s",
                  "email": "%s",
                  "password": "%s",
                  "confirmPassword": "%s",
                  "acceptedTerms": true
                }
                """.formatted(PHONE, EMAIL, PASSWORD, PASSWORD),
                201
        );

        totpSecret = register.get("totp").get("secret").asText();

        postJson(
                "/api/v1/auth/totp/confirm",
                """
                {"phoneNumber": "%s", "code": "%s"}
                """.formatted(PHONE, codeFor(totpSecret)),
                200
        );
    }

    private String login() throws Exception {

        JsonNode data = postJson(
                "/api/v1/auth/login",
                """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD),
                200
        );

        String token = data.get("accessToken").asText();

        assertTrue(token != null && !token.isBlank());

        return token;
    }

    private String codeFor(String secret) {
        return totpService.generateCodeForStep(
                secret,
                totpService.currentTimeStep()
        );
    }

    private JsonNode getMe() throws Exception {

        MvcResult result = mockMvc.perform(
                        get("/api/v1/auth/me")
                                .header("Authorization", "Bearer " + accessToken)
                )
                .andExpect(status().isOk())
                .andReturn();

        return readData(result);
    }

    private JsonNode putJson(String body, int expectedStatus) throws Exception {

        MvcResult result = mockMvc.perform(
                        put("/api/v1/users/me")
                                .header("Authorization", "Bearer " + accessToken)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body)
                )
                .andExpect(status().is(expectedStatus))
                .andReturn();

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        assertEquals(
                expectedStatus < 400,
                root.get("success").asBoolean()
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

        MvcResult result = mockMvc.perform(
                        post(path)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body)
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

    private JsonNode readData(MvcResult result) throws Exception {

        JsonNode root = objectMapper.readTree(
                result.getResponse().getContentAsString()
        );

        return root.get("data");
    }
}