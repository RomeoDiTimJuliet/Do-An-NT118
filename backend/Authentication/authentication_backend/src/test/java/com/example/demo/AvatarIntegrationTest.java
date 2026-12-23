package com.example.demo;

import com.example.demo.service.user.AvatarService;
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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiem thu {@code PUT/DELETE /users/me/avatar} va {@code GET /users/{id}/avatar}. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AvatarIntegrationTest {

    private static final String PHONE = "0938777002";
    private static final String EMAIL = "avatar.test@example.com";
    private static final String PASSWORD = "MatKhau123";

    /** Chu ky PNG + vai byte: du de qua kiem tra loai file. */
    private static final byte[] PNG = {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TotpService totpService;

    private static boolean registered;

    private String accessToken;
    private long userId;

    @BeforeEach
    void setUp() throws Exception {
        if (!registered) {
            JsonNode register = postJson("/api/v1/auth/register", """
                    {"lastName": "Tran", "firstName": "Anh", "phoneNumber": "%s",
                     "email": "%s", "password": "%s", "confirmPassword": "%s",
                     "acceptedTerms": true}
                    """.formatted(PHONE, EMAIL, PASSWORD, PASSWORD), 201);
            String secret = register.get("totp").get("secret").asText();
            postJson("/api/v1/auth/totp/confirm", """
                    {"phoneNumber": "%s", "code": "%s"}
                    """.formatted(PHONE, totpService.generateCodeForStep(
                    secret, totpService.currentTimeStep())), 200);
            registered = true;
        }
        accessToken = postJson("/api/v1/auth/login", """
                {"phoneNumber": "%s", "password": "%s"}
                """.formatted(PHONE, PASSWORD), 200).get("accessToken").asText();
        userId = me().get("id").asLong();
        mockMvc.perform(delete("/api/v1/users/me/avatar").header("Authorization", bearer()))
                .andExpect(status().isOk());
    }

    @Test
    void avatarRequiresLogin() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avatar").content(PNG))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/users/" + userId + "/avatar"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void uploadThenDownloadReturnsSameBytesAndVersion() throws Exception {
        assertTrue(me().get("avatarVersion").isNull());

        MvcResult r = mockMvc.perform(put("/api/v1/users/me/avatar")
                        .header("Authorization", bearer())
                        .contentType(MediaType.IMAGE_PNG).content(PNG))
                .andExpect(status().isOk()).andReturn();
        JsonNode profile = objectMapper.readTree(r.getResponse().getContentAsString()).get("data");
        assertTrue(profile.get("avatarVersion").asLong() > 0);

        byte[] got = mockMvc.perform(get("/api/v1/users/" + userId + "/avatar")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andReturn().getResponse().getContentAsByteArray();
        assertArrayEquals(PNG, got);
        assertEquals(profile.get("avatarVersion").asLong(), me().get("avatarVersion").asLong());
    }

    @Test
    void rejectsNonImageAndTooLarge() throws Exception {
        // Header noi la PNG nhung byte khong phai anh -> tu choi (khong tin Content-Type).
        mockMvc.perform(put("/api/v1/users/me/avatar").header("Authorization", bearer())
                        .contentType(MediaType.IMAGE_PNG).content("<html>x</html>".getBytes()))
                .andExpect(status().isBadRequest());

        byte[] big = new byte[AvatarService.MAX_BYTES + 1];
        System.arraycopy(PNG, 0, big, 0, PNG.length);
        mockMvc.perform(put("/api/v1/users/me/avatar").header("Authorization", bearer())
                        .contentType(MediaType.IMAGE_PNG).content(big))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/v1/users/me/avatar").header("Authorization", bearer())
                        .contentType(MediaType.IMAGE_PNG).content(new byte[0]))
                .andExpect(status().isBadRequest());

        assertTrue(me().get("avatarVersion").isNull());
    }

    @Test
    void etagGives304WhenUnchanged() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avatar").header("Authorization", bearer())
                .contentType(MediaType.IMAGE_PNG).content(PNG)).andExpect(status().isOk());
        String etag = mockMvc.perform(get("/api/v1/users/" + userId + "/avatar")
                        .header("Authorization", bearer()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getHeader("ETag");
        assertTrue(etag != null && !etag.isEmpty());
        mockMvc.perform(get("/api/v1/users/" + userId + "/avatar")
                        .header("Authorization", bearer()).header("If-None-Match", etag))
                .andExpect(status().isNotModified());
    }

    @Test
    void deleteRemovesAvatar() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avatar").header("Authorization", bearer())
                .contentType(MediaType.IMAGE_PNG).content(PNG)).andExpect(status().isOk());
        mockMvc.perform(delete("/api/v1/users/me/avatar").header("Authorization", bearer()))
                .andExpect(status().isOk());

        assertTrue(me().get("avatarVersion").isNull());
        mockMvc.perform(get("/api/v1/users/" + userId + "/avatar")
                        .header("Authorization", bearer()))
                .andExpect(status().isNotFound());
    }

    private String bearer() {
        return "Bearer " + accessToken;
    }

    private JsonNode me() throws Exception {
        MvcResult r = mockMvc.perform(get("/api/v1/auth/me").header("Authorization", bearer()))
                .andExpect(status().isOk()).andReturn();
        return objectMapper.readTree(r.getResponse().getContentAsString()).get("data");
    }

    private JsonNode postJson(String path, String body, int expected) throws Exception {
        MvcResult r = mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected)).andReturn();
        JsonNode root = objectMapper.readTree(r.getResponse().getContentAsString());
        return root.has("data") && !root.get("data").isNull() ? root.get("data") : root;
    }
}
