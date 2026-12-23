package com.example.demo.proxy;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem tra lop bao ve cua proxy study.
 *
 * <p>Proxy khong duoc tro thanh lo hong: {@code /api/v1/study-sessions/**}
 * phai yeu cau token nhu moi endpoint khac, va phai tra 401 dung envelope ma
 * app da biet doc.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudyProxySecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void readingStudyStateRequiresToken() throws Exception {

        mockMvc.perform(get("/api/v1/study-sessions/active"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void startingSessionRequiresToken() throws Exception {

        mockMvc.perform(post("/api/v1/study-sessions/start"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void faceDownAndPickUpRequireToken() throws Exception {

        mockMvc.perform(post("/api/v1/study-sessions/41/face-down"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/study-sessions/41/pick-up"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void heartbeatEndpointsRequireToken() throws Exception {

        mockMvc.perform(post("/api/v1/study-sessions/active/heartbeat"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/study-sessions/41/heartbeat"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void goalsScheduleAndFlashcardProxiesRequireToken() throws Exception {

        mockMvc.perform(get("/api/v1/study-goals").param("date", "2026-11-17"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));

        mockMvc.perform(post("/api/v1/schedule-events"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/schedule-events/export.ics"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/flashcards/sets"))
                .andExpect(status().isUnauthorized());
    }

    /** Token rac khong duoc di qua: filter kiem tra chu ky va session DB. */
    @Test
    void garbageTokenIsRejected() throws Exception {

        mockMvc.perform(get("/api/v1/study-sessions/active")
                        .header("Authorization", "Bearer khong-phai-jwt"))
                .andExpect(status().isUnauthorized());
    }
}
