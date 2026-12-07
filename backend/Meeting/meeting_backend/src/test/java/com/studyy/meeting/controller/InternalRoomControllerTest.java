package com.studyy.meeting.controller;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.studyy.meeting.service.LiveKitRoomClient;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest
@ActiveProfiles("test")
class InternalRoomControllerTest {

    @Autowired
    InternalRoomController controller;

    @MockitoBean
    LiveKitRoomClient livekit;

    MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void kicksTheUserOutOfTheGroupRoom() throws Exception {
        mvc.perform(post("/internal/rooms/7/kick/42").header("X-Internal-Secret", "test-internal-secret"))
                .andExpect(status().isOk());

        verify(livekit).removeParticipant("group-7", "42");
    }

    @Test
    void rejectsMissingOrWrongSecret() throws Exception {
        mvc.perform(post("/internal/rooms/7/kick/42")).andExpect(status().isForbidden());
        mvc.perform(post("/internal/rooms/7/kick/42").header("X-Internal-Secret", "nope"))
                .andExpect(status().isForbidden());

        verify(livekit, never()).removeParticipant("group-7", "42");
    }
}
