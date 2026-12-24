package com.studyy.group.push;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.studyy.group.client.MeetingKicker;
import com.studyy.group.controller.GroupController;
import com.studyy.group.controller.InternalRoomController;
import com.studyy.group.exception.GlobalExceptionHandler;
import com.studyy.group.repository.DeviceTokenRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.security.Principal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

@SpringBootTest
@ActiveProfiles("test")
class GroupPushTest {

    record Sent(List<String> tokens, Map<String, String> data) {
    }

    static final List<Sent> SENT = new ArrayList<>();
    static final List<long[]> KICKED = new ArrayList<>();

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        PushSender recordingSender() {
            return (Collection<String> tokens, Map<String, String> data) -> {
                SENT.add(new Sent(new ArrayList<>(tokens), data));
                return List.of();
            };
        }

        @Bean
        @Primary
        MeetingKicker recordingKicker() {
            return (groupId, userId) -> KICKED.add(new long[]{groupId, userId});
        }
    }

    private static final Principal ALICE = new UsernamePasswordAuthenticationToken("1", null);
    private static final Principal BOB = new UsernamePasswordAuthenticationToken("2", null);
    private static final Principal CAROL = new UsernamePasswordAuthenticationToken("3", null);

    @Autowired
    GroupController controller;
    @Autowired
    InternalRoomController internal;
    @Autowired
    GlobalExceptionHandler advice;
    @Autowired
    DeviceTokenRepository deviceTokens;

    MockMvc mvc;
    long groupId;

    @BeforeEach
    void setUp() throws Exception {
        SENT.clear();
        KICKED.clear();
        deviceTokens.deleteAll();
        mvc = MockMvcBuilders.standaloneSetup(controller, internal).setControllerAdvice(advice).build();
        String res = send(ALICE, "/api/v1/groups",
                "{\"name\":\"Nhom Push\",\"maxMembers\":5,\"displayName\":\"An\"}");
        groupId = ((Number) JsonPath.read(res, "$.data.id")).longValue();
        send(BOB, "/api/v1/groups/" + groupId + "/join", "{\"displayName\":\"Binh\"}");
        send(CAROL, "/api/v1/groups/" + groupId + "/join", "{\"displayName\":\"Chi\"}");
        send(ALICE, "/api/v1/groups/devices", "{\"token\":\"tok-alice\"}");
        send(BOB, "/api/v1/groups/devices", "{\"token\":\"tok-bob\"}");
        send(CAROL, "/api/v1/groups/devices", "{\"token\":\"tok-carol\"}");
    }

    private String send(Principal who, String path, String body) throws Exception {
        return mvc.perform(post(path).principal(who)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void messageNotifiesEveryoneExceptSender() throws Exception {
        send(ALICE, "/api/v1/groups/" + groupId + "/messages", "{\"content\":\"xin chao\"}");

        assertEquals(1, SENT.size());
        Sent sent = SENT.get(0);
        assertEquals(List.of("tok-bob", "tok-carol"), sent.tokens().stream().sorted().toList());
        assertEquals("group_message", sent.data().get("type"));
        assertEquals(String.valueOf(groupId), sent.data().get("groupId"));
        assertEquals("An", sent.data().get("senderName"));
        assertEquals("xin chao", sent.data().get("body"));
        assertEquals("Nhom Push", sent.data().get("groupName"));
    }

    @Test
    void recallTellsOthersToDropTheNotification() throws Exception {
        String res = send(ALICE, "/api/v1/groups/" + groupId + "/messages", "{\"content\":\"nham\"}");
        long messageId = ((Number) JsonPath.read(res, "$.data.id")).longValue();
        SENT.clear();

        mvc.perform(delete("/api/v1/groups/" + groupId + "/messages/" + messageId).principal(ALICE))
                .andExpect(status().isOk());

        assertEquals(1, SENT.size());
        assertEquals("group_message_cancel", SENT.get(0).data().get("type"));
        assertEquals(String.valueOf(messageId), SENT.get(0).data().get("messageId"));
        assertTrue(!SENT.get(0).tokens().contains("tok-alice"));
    }

    @Test
    void roomWithPeopleNotifiesOutsidersAndClearsInsiders() throws Exception {
        mvc.perform(post("/internal/rooms/" + groupId)
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":[1]}"))
                .andExpect(status().isOk());

        Sent call = SENT.stream().filter(s -> "group_call".equals(s.data().get("type"))).findFirst().orElseThrow();
        assertEquals(List.of("tok-bob", "tok-carol"), call.tokens().stream().sorted().toList());
        assertEquals("1", call.data().get("count"));
        Sent cancel = SENT.stream().filter(s -> "group_call_cancel".equals(s.data().get("type"))).findFirst().orElseThrow();
        assertEquals(List.of("tok-alice"), cancel.tokens());
    }

    private void room(String ids) throws Exception {
        mvc.perform(post("/internal/rooms/" + groupId)
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":" + ids + "}"))
                .andExpect(status().isOk());
    }

    private long calls() {
        return SENT.stream().filter(s -> "group_call".equals(s.data().get("type"))).count();
    }

    @Test
    void callIsPushedOnlyOnceWhileTheRoomStaysOccupied() throws Exception {
        room("[1]");
        assertEquals(1, calls());

        room("[1,2]");              // người thứ hai vào: không đẩy lại
        room("[1,2,3]");
        assertEquals(1, calls());

        room("[]");                 // hết người rồi lại có người đầu tiên: đẩy lại
        room("[2]");
        assertEquals(2, calls());
    }

    @Test
    void latecomerOnlyClearsTheirOwnNotification() throws Exception {
        room("[1]");
        SENT.clear();
        room("[1,2]");

        assertEquals(0, calls());
        Sent cancel = SENT.stream().filter(s -> "group_call_cancel".equals(s.data().get("type")))
                .findFirst().orElseThrow();
        assertTrue(cancel.tokens().contains("tok-bob"));
    }

    @Test
    void blockingAMemberKicksThemOutAndTellsTheirDevice() throws Exception {
        mvc.perform(post("/api/v1/groups/" + groupId + "/blocks").principal(ALICE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":2}"))
                .andExpect(status().isOk());

        assertEquals(1, KICKED.size());
        assertEquals(groupId, KICKED.get(0)[0]);
        assertEquals(2L, KICKED.get(0)[1]);
        Sent blocked = SENT.stream().filter(s -> "group_blocked".equals(s.data().get("type")))
                .findFirst().orElseThrow();
        assertEquals(List.of("tok-bob"), blocked.tokens());
        assertEquals("Nhom Push", blocked.data().get("groupName"));
    }

    @Test
    void blockedUserSeesTheFlagOnGroupDetails() throws Exception {
        mvc.perform(post("/api/v1/groups/" + groupId + "/blocks").principal(ALICE)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userId\":2}"))
                .andExpect(status().isOk());

        String res = mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get("/api/v1/groups/" + groupId).principal(BOB))
                .andReturn().getResponse().getContentAsString();
        assertEquals(Boolean.TRUE, JsonPath.read(res, "$.data.blocked"));
        assertEquals(Boolean.FALSE, JsonPath.read(res, "$.data.joined"));
    }

    @Test
    void emptyRoomClearsEveryone() throws Exception {
        mvc.perform(post("/internal/rooms/" + groupId)
                        .header("X-Internal-Secret", "test-internal-secret")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":[]}"))
                .andExpect(status().isOk());

        assertTrue(SENT.stream().allMatch(s -> "group_call_cancel".equals(s.data().get("type"))));
        assertEquals(3, SENT.stream().mapToInt(s -> s.tokens().size()).sum());
    }

    @Test
    void internalEndpointRejectsMissingOrWrongSecret() throws Exception {
        mvc.perform(post("/internal/rooms/" + groupId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":[1]}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/internal/rooms/" + groupId).header("X-Internal-Secret", "nope")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"userIds\":[1]}"))
                .andExpect(status().isForbidden());
        assertTrue(SENT.isEmpty());
    }

    @Test
    void tokenMovesToTheLatestAccountOnTheSameDevice() throws Exception {
        send(BOB, "/api/v1/groups/devices", "{\"token\":\"tok-alice\"}");

        send(CAROL, "/api/v1/groups/" + groupId + "/messages", "{\"content\":\"hi\"}");
        List<String> recipients = SENT.get(0).tokens();
        assertEquals(List.of("tok-alice", "tok-alice", "tok-bob").stream().distinct().sorted().toList(),
                recipients.stream().distinct().sorted().toList());
        assertEquals(1, recipients.stream().filter("tok-alice"::equals).count());
    }

    @Test
    void unregisterStopsDelivery() throws Exception {
        send(BOB, "/api/v1/groups/devices/unregister", "{\"token\":\"tok-bob\"}");

        send(ALICE, "/api/v1/groups/" + groupId + "/messages", "{\"content\":\"hi\"}");
        assertEquals(List.of("tok-carol"), SENT.get(0).tokens());
    }
}
