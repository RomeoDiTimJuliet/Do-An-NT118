package com.example.demo;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Quan tri noi dung: bo flashcard, de, nhom. H2 cua test khong co cac schema study/test/grp
 * (do cac service khac so huu) nen test tu dung cac bang toi thieu truoc khi chay.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminContentApiIntegrationTest {

    private static final String PASSWORD = "MatKhau123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;

    private static boolean schemaReady;
    private static String adminToken;
    private static long ownerId;

    @BeforeAll
    static void noop() {
    }

    private void prepare() throws Exception {
        if (schemaReady) {
            return;
        }
        for (String ddl : DDL) {
            jdbc.execute(ddl);
        }
        JsonNode login = call(post("/api/v1/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                // IP rieng: test dang nhap sai cua AdminApiIntegrationTest da khoa 127.0.0.1 trong cung context
                .header("CF-Connecting-IP", "10.20.30.40")
                .content("{\"username\":\"admin\",\"password\":\"AdminTest123!\"}"), 200);
        adminToken = login.get("accessToken").asText();

        JsonNode reg = call(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"lastName":"Chu","firstName":"Noi","phoneNumber":"0911222333",
                         "email":"noi.dung@example.com","password":"%s","confirmPassword":"%s",
                         "acceptedTerms":true}
                        """.formatted(PASSWORD, PASSWORD)), 201);
        ownerId = reg.get("userId").asLong();
        schemaReady = true;
    }

    // ------------------------------------------------------------------

    @Test
    void contentApisRequireAdminToken() throws Exception {
        prepare();
        for (String path : new String[]{"/flashcard-sets", "/tests", "/groups"}) {
            mockMvc.perform(get("/api/v1/admin" + path)).andExpect(status().isUnauthorized());
            mockMvc.perform(get("/api/v1/admin" + path).header("Authorization", "Bearer sai"))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/admin/groups").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void flashcardSetCrud() throws Exception {
        prepare();
        JsonNode created = call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"userId":%d,"name":"Tu vung Anh","description":"Bai 1","visibility":"PUBLIC",
                 "cards":[{"term":"cat","definition":"con meo"},{"term":"dog","definition":"con cho"}]}
                """.formatted(ownerId)), 201);
        long id = created.get("set").get("id").asLong();
        assertEquals(2, created.get("cards").size());
        assertEquals("Chu Noi", created.get("set").get("ownerName").asText().replace("  ", " "));

        JsonNode list = call(admin(get("/api/v1/admin/flashcard-sets?q=VOCAB-KHONG-CO")), 200);
        assertEquals(0, list.get("totalElements").asLong());
        list = call(admin(get("/api/v1/admin/flashcard-sets?q=tu vung&size=5")), 200);
        assertEquals(1, list.get("totalElements").asLong(), list.toString());
        assertEquals(2, list.get("content").get(0).get("cardCount").asLong());

        JsonNode updated = call(admin(put("/api/v1/admin/flashcard-sets/" + id), """
                {"name":"Tu vung Anh 2","description":"Doi","visibility":"PRIVATE"}
                """), 200);
        assertEquals("Tu vung Anh 2", updated.get("set").get("name").asText());
        assertEquals("PRIVATE", updated.get("set").get("visibility").asText());

        JsonNode withCard = call(admin(post("/api/v1/admin/flashcard-sets/" + id + "/cards"), """
                {"term":"bird","definition":"con chim"}
                """), 201);
        assertEquals(3, withCard.get("cards").size());
        long cardId = withCard.get("cards").get(2).get("id").asLong();

        JsonNode editedCard = call(admin(put("/api/v1/admin/flashcard-sets/" + id + "/cards/" + cardId), """
                {"term":"bird","definition":"chim"}
                """), 200);
        assertEquals("chim", editedCard.get("cards").get(2).get("definition").asText());

        JsonNode afterRemove = call(admin(delete("/api/v1/admin/flashcard-sets/" + id + "/cards/" + cardId)), 200);
        assertEquals(2, afterRemove.get("cards").size());

        call(admin(get("/api/v1/admin/flashcard-sets/" + id)), 200);
        mockMvc.perform(admin(delete("/api/v1/admin/flashcard-sets/" + id))).andExpect(status().isOk());
        mockMvc.perform(admin(get("/api/v1/admin/flashcard-sets/" + id))).andExpect(status().isNotFound());
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM study.flashcards WHERE set_id = ?", Integer.class, id));

        // chu so huu khong ton tai -> 400
        mockMvc.perform(admin(post("/api/v1/admin/flashcard-sets")).content("""
                {"userId":999999,"name":"x"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testCrudWithQuestions() throws Exception {
        prepare();
        JsonNode created = call(admin(post("/api/v1/admin/tests"), """
                {"ownerUserId":%d,"title":"De Toan 1","description":"Giua ky","durationSeconds":1800}
                """.formatted(ownerId)), 201);
        long id = created.get("test").get("id").asLong();
        assertEquals("DRAFT", created.get("test").get("status").asText());
        assertEquals(8, created.get("test").get("code").asText().length());

        // 2 dap an dung -> 400
        mockMvc.perform(admin(post("/api/v1/admin/tests/" + id + "/questions")).content("""
                {"content":"1+1?","options":[{"content":"2","correct":true},{"content":"3","correct":true}]}"""))
                .andExpect(status().isBadRequest());

        // xuat ban khi chua co cau hoi -> 400
        mockMvc.perform(admin(put("/api/v1/admin/tests/" + id)).content("""
                {"title":"De Toan 1","description":"Giua ky","durationSeconds":1800,"status":"PUBLISHED"}"""))
                .andExpect(status().isBadRequest());

        JsonNode q1 = call(admin(post("/api/v1/admin/tests/" + id + "/questions"), """
                {"content":"1+1?","options":[{"content":"2","correct":true},{"content":"3","correct":false}]}
                """), 201);
        call(admin(post("/api/v1/admin/tests/" + id + "/questions"), """
                {"content":"2+2?","options":[{"content":"4","correct":true},{"content":"5","correct":false}]}
                """), 201);
        JsonNode detail = call(admin(get("/api/v1/admin/tests/" + id)), 200);
        assertEquals(2, detail.get("test").get("questionCount").asInt());
        assertEquals(2, detail.get("questions").size());
        long firstQuestion = q1.get("questions").get(0).get("id").asLong();

        JsonNode published = call(admin(put("/api/v1/admin/tests/" + id), """
                {"title":"De Toan 1 (sua)","description":"Giua ky","durationSeconds":900,
                 "status":"PUBLISHED","shuffleAnswers":true}
                """), 200);
        assertEquals("PUBLISHED", published.get("test").get("status").asText());
        assertEquals(900, published.get("test").get("durationSeconds").asInt());
        assertTrue(published.get("test").get("shuffleAnswers").asBoolean());
        assertFalse(published.get("test").get("publishedAt").isNull());

        JsonNode edited = call(admin(put("/api/v1/admin/tests/" + id + "/questions/" + firstQuestion), """
                {"content":"Mot cong mot?","options":[{"content":"2","correct":true},{"content":"11","correct":false},
                 {"content":"0","correct":false}]}
                """), 200);
        assertEquals(3, edited.get("questions").get(0).get("options").size());

        JsonNode removed = call(admin(delete("/api/v1/admin/tests/" + id + "/questions/" + firstQuestion)), 200);
        assertEquals(1, removed.get("questions").size());
        assertEquals(1, removed.get("questions").get(0).get("order").asInt());
        assertEquals(1, removed.get("test").get("questionCount").asInt());

        JsonNode list = call(admin(get("/api/v1/admin/tests?q=toan")), 200);
        assertEquals(1, list.get("totalElements").asLong());

        mockMvc.perform(admin(delete("/api/v1/admin/tests/" + id))).andExpect(status().isOk());
        mockMvc.perform(admin(get("/api/v1/admin/tests/" + id))).andExpect(status().isNotFound());
        assertEquals(0, call(admin(get("/api/v1/admin/tests?q=toan")), 200).get("totalElements").asLong());
    }

    @Test
    void groupCrudWithMembersAndBlocks() throws Exception {
        prepare();
        JsonNode created = call(admin(post("/api/v1/admin/groups"), """
                {"ownerUserId":%d,"name":"Nhom On Thi","description":"Hoc cung nhau","maxMembers":10,"password":"abc123"}
                """.formatted(ownerId)), 201);
        long id = created.get("group").get("id").asLong();
        assertEquals(6, created.get("group").get("code").asText().length());
        assertTrue(created.get("group").get("hasPassword").asBoolean());
        assertEquals(1, created.get("members").size());
        assertEquals("OWNER", created.get("members").get(0).get("role").asText());

        // them thanh vien va chan bang SQL (thao tac cua nguoi dung that, khong phai cua admin)
        jdbc.update("INSERT INTO grp.group_members (group_id, user_id, display_name, role) VALUES (?, 777, 'Bao', 'MEMBER')", id);
        jdbc.update("INSERT INTO grp.group_blocks (group_id, user_id, user_name) VALUES (?, 888, 'Kẻ phá')", id);
        jdbc.update("INSERT INTO grp.group_messages (group_id, sender_user_id, sender_name, content) VALUES (?, 777, 'Bao', 'hi')", id);

        JsonNode detail = call(admin(get("/api/v1/admin/groups/" + id)), 200);
        assertEquals(2, detail.get("members").size());
        assertEquals(1, detail.get("blocks").size());
        assertEquals(2, detail.get("group").get("memberCount").asLong());

        // giam gioi han duoi so thanh vien -> 400 (3 thanh vien, gioi han 2)
        jdbc.update("INSERT INTO grp.group_members (group_id, user_id, display_name, role) VALUES (?, 778, 'Cuong', 'MEMBER')", id);
        mockMvc.perform(admin(put("/api/v1/admin/groups/" + id)).content("""
                {"name":"Nhom On Thi","maxMembers":2}""")).andExpect(status().isBadRequest());
        jdbc.update("DELETE FROM grp.group_members WHERE group_id = ? AND user_id = 778", id);

        JsonNode updated = call(admin(put("/api/v1/admin/groups/" + id), """
                {"name":"Nhom On Thi 2","description":"Moi","maxMembers":20,"clearPassword":true}
                """), 200);
        assertEquals("Nhom On Thi 2", updated.get("group").get("name").asText());
        assertEquals(20, updated.get("group").get("maxMembers").asInt());
        assertFalse(updated.get("group").get("hasPassword").asBoolean());

        // khong xoa duoc chu nhom
        mockMvc.perform(admin(delete("/api/v1/admin/groups/" + id + "/members/" + ownerId)))
                .andExpect(status().isBadRequest());

        JsonNode afterKick = call(admin(delete("/api/v1/admin/groups/" + id + "/members/777")), 200);
        assertEquals(1, afterKick.get("members").size());
        JsonNode afterUnblock = call(admin(delete("/api/v1/admin/groups/" + id + "/blocks/888")), 200);
        assertEquals(0, afterUnblock.get("blocks").size());

        JsonNode list = call(admin(get("/api/v1/admin/groups?q=on thi")), 200);
        assertEquals(1, list.get("totalElements").asLong());

        mockMvc.perform(admin(delete("/api/v1/admin/groups/" + id))).andExpect(status().isOk());
        mockMvc.perform(admin(get("/api/v1/admin/groups/" + id))).andExpect(status().isNotFound());
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM grp.group_messages WHERE group_id = ?", Integer.class, id));
    }

    @Test
    void contentActionsAreWrittenToAuditLog() throws Exception {
        prepare();
        call(admin(post("/api/v1/admin/groups"), """
                {"ownerUserId":%d,"name":"Nhom Nhat Ky"}
                """.formatted(ownerId)), 201);
        JsonNode audit = call(admin(get("/api/v1/admin/audit?size=50")), 200);
        boolean found = false;
        for (JsonNode entry : audit.get("content")) {
            if ("GROUP_CREATED".equals(entry.get("action").asText())
                    && entry.get("targetPhone").asText().contains("Nhom Nhat Ky")) {
                found = true;
                assertEquals("Tạo nhóm", entry.get("actionLabel").asText());
                assertEquals("admin", entry.get("adminUsername").asText());
                assertTrue(entry.get("targetPhone").asText().contains("Nhom Nhat Ky"));
            }
        }
        assertTrue(found, "audit phai co GROUP_CREATED: " + audit);
    }

    // ------------------------------------------------------------------

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder builder) {
        return builder.contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + adminToken);
    }

    private MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder builder, String body) {
        return admin(builder).content(body);
    }

    private JsonNode call(MockHttpServletRequestBuilder builder, int expected) throws Exception {
        String json = mockMvc.perform(builder).andExpect(status().is(expected))
                .andReturn().getResponse().getContentAsString();
        JsonNode root = objectMapper.readTree(json);
        assertTrue(root.get("success").asBoolean(), json);
        return root.get("data");
    }

    private static final String[] DDL = {
            "CREATE SCHEMA IF NOT EXISTS study",
            "CREATE SCHEMA IF NOT EXISTS test",
            "CREATE SCHEMA IF NOT EXISTS grp",
            """
            CREATE TABLE IF NOT EXISTS study.flashcard_sets (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, version BIGINT NOT NULL DEFAULT 0,
              user_id BIGINT NOT NULL, folder_id BIGINT, name VARCHAR(200) NOT NULL, description VARCHAR(2000),
              visibility VARCHAR(10) NOT NULL DEFAULT 'PRIVATE',
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS study.flashcards (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, set_id BIGINT NOT NULL,
              term VARCHAR(500) NOT NULL, definition VARCHAR(2000) NOT NULL, sort_order INTEGER NOT NULL DEFAULT 0,
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS study.flashcard_progress (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id BIGINT NOT NULL,
              card_id BIGINT NOT NULL, status VARCHAR(10) NOT NULL,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS study.flashcard_images (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, card_id BIGINT NOT NULL,
              side VARCHAR(5) NOT NULL, content_type VARCHAR(30) NOT NULL, data BYTEA NOT NULL,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS study.flashcard_study_results (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, user_id BIGINT NOT NULL, set_id BIGINT NOT NULL,
              mastered_count INTEGER NOT NULL DEFAULT 0, review_count INTEGER NOT NULL DEFAULT 0,
              duration_seconds BIGINT NOT NULL DEFAULT 0, study_session_id BIGINT,
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS test.tests (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, owner_user_id BIGINT NOT NULL,
              code VARCHAR(16) NOT NULL UNIQUE, title VARCHAR(200) NOT NULL, description VARCHAR(2000) NOT NULL,
              duration_seconds INTEGER NOT NULL, question_count INTEGER NOT NULL DEFAULT 0,
              status VARCHAR(20) NOT NULL DEFAULT 'DRAFT', published_at TIMESTAMP WITH TIME ZONE,
              shuffle_questions BOOLEAN NOT NULL DEFAULT FALSE, shuffle_answers BOOLEAN NOT NULL DEFAULT FALSE,
              show_results BOOLEAN NOT NULL DEFAULT TRUE, deleted_at TIMESTAMP WITH TIME ZONE,
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              version BIGINT NOT NULL DEFAULT 0)""",
            """
            CREATE TABLE IF NOT EXISTS test.test_questions (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, test_id BIGINT NOT NULL,
              question_order INTEGER NOT NULL, content TEXT NOT NULL,
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              CONSTRAINT uq_test_question_order UNIQUE (test_id, question_order))""",
            """
            CREATE TABLE IF NOT EXISTS test.test_question_options (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, question_id BIGINT NOT NULL,
              option_order INTEGER NOT NULL, content TEXT NOT NULL, is_correct BOOLEAN NOT NULL DEFAULT FALSE,
              CONSTRAINT uq_test_option_order UNIQUE (question_id, option_order))""",
            """
            CREATE TABLE IF NOT EXISTS test.test_attempt_answers (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, attempt_id BIGINT NOT NULL,
              question_id BIGINT NOT NULL, selected_option_id BIGINT NOT NULL, is_correct BOOLEAN)""",
            """
            CREATE TABLE IF NOT EXISTS grp.study_groups (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, code VARCHAR(8) NOT NULL UNIQUE,
              owner_user_id BIGINT NOT NULL, name VARCHAR(100) NOT NULL, description VARCHAR(500) NOT NULL DEFAULT '',
              max_members INTEGER NOT NULL DEFAULT 50, password_hash VARCHAR(100),
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              deleted_at TIMESTAMP WITH TIME ZONE)""",
            """
            CREATE TABLE IF NOT EXISTS grp.group_members (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, group_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
              display_name VARCHAR(100) NOT NULL, role VARCHAR(10) NOT NULL DEFAULT 'MEMBER',
              joined_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              UNIQUE (group_id, user_id))""",
            """
            CREATE TABLE IF NOT EXISTS grp.group_blocks (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, group_id BIGINT NOT NULL, user_id BIGINT NOT NULL,
              user_name VARCHAR(100) NOT NULL,
              blocked_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
              UNIQUE (group_id, user_id))""",
            """
            CREATE TABLE IF NOT EXISTS grp.group_messages (
              id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY, group_id BIGINT NOT NULL,
              sender_user_id BIGINT NOT NULL, sender_name VARCHAR(100) NOT NULL, content VARCHAR(2000) NOT NULL,
              created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP)""",
            """
            CREATE TABLE IF NOT EXISTS grp.group_message_files (
              message_id BIGINT PRIMARY KEY, data BYTEA NOT NULL)"""
    };
}
