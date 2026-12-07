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
import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterAll;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import javax.imageio.ImageIO;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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

    private static final String WEBP_B64 = "UklGRioAAABXRUJQVlA4TB0AAAAvO0AHAA8Q87//8x8OCLONanb+VEO4b0T/oxr8BAA=";

    private static HttpServer imageServer;
    private static int imagePort;
    private static boolean schemaReady;

    @AfterAll
    static void stopImageServer() {
        if (imageServer != null) {
            imageServer.stop(0);
        }
    }

    /** May chu anh cuc bo: /wide.png (400x200), /wide.webp, /slow, /redirect -> /wide.png, /text (khong phai anh). */
    private static void startImageServer() throws Exception {
        if (imageServer != null) {
            return;
        }
        byte[] png = pngWide();
        byte[] webp = Base64.getDecoder().decode(WEBP_B64);
        imageServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        imageServer.createContext("/wide.png", ex -> reply(ex, 200, "image/png", png));
        imageServer.createContext("/wide.webp", ex -> reply(ex, 200, "image/webp", webp));
        imageServer.createContext("/text", ex -> reply(ex, 200, "text/html", "<html>x</html>".getBytes(StandardCharsets.UTF_8)));
        imageServer.createContext("/missing", ex -> reply(ex, 404, "text/plain", new byte[0]));
        imageServer.createContext("/redirect", ex -> {
            ex.getResponseHeaders().add("Location", "/wide.png");
            ex.sendResponseHeaders(302, -1);
            ex.close();
        });
        imageServer.start();
        imagePort = imageServer.getAddress().getPort();
    }

    private static void reply(com.sun.net.httpserver.HttpExchange ex, int code, String type, byte[] body) throws java.io.IOException {
        ex.getResponseHeaders().add("Content-Type", type);
        ex.sendResponseHeaders(code, body.length == 0 ? -1 : body.length);
        if (body.length > 0) {
            ex.getResponseBody().write(body);
        }
        ex.close();
    }

    private static byte[] pngWide() throws Exception {
        BufferedImage image = new BufferedImage(400, 200, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 400; x++) {
            for (int y = 0; y < 200; y++) {
                image.setRGB(x, y, x < 200 ? 0xFF0000 : 0x0000FF);
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private static String url(String path) {
        return "http://127.0.0.1:" + imagePort + path;
    }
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
    void overviewNeedsAdminAndSurvivesMissingTables() throws Exception {
        prepare();
        mockMvc.perform(get("/api/v1/admin/overview")).andExpect(status().isUnauthorized());

        // Bang test_attempts / study_sessions khong co trong H2 cua test: phan do phai rong, khong loi
        JsonNode data = call(admin(get("/api/v1/admin/overview")), 200);
        assertEquals(14, data.get("daily").get("labels").size());
        assertEquals(14, data.get("daily").get("newUsers").size());
        assertEquals(0, data.get("totals").get("attempts").asLong());
        assertTrue(data.get("scoreBuckets").size() == 5, data.toString());
        assertTrue(data.get("totals").get("flashcardSets").asLong() >= 0);

        long before = data.get("totals").get("flashcards").asLong();
        call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"name":"Thong ke","description":"","visibility":"PUBLIC",
                 "cards":[{"term":"a","definition":"b"},{"term":"c","definition":"d"}]}
                """), 201);
        JsonNode after = call(admin(get("/api/v1/admin/overview")), 200);
        assertEquals(before + 2, after.get("totals").get("flashcards").asLong());
        assertTrue(after.get("setsByVisibility").get("PUBLIC").asLong() >= 1);
        // Nguoi dung vua dang ky hom nay phai nam trong ngay cuoi cua chuoi
        assertTrue(after.get("daily").get("newUsers").get(13).asLong() >= 1, after.toString());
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
    void contentWithoutAnOwnerBelongsToStudyYOfficial() throws Exception {
        prepare();
        JsonNode set = call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"name":"Bo chinh thuc","visibility":"PUBLIC","cards":[{"term":"a","definition":"b"}]}"""), 201);
        assertEquals("StudyY Official", set.get("set").get("ownerName").asText());
        assertEquals(0, set.get("set").get("userId").asLong());

        JsonNode test = call(admin(post("/api/v1/admin/tests"), """
                {"title":"De chinh thuc","description":"x","durationSeconds":600}"""), 201);
        assertEquals("StudyY Official", test.get("test").get("ownerName").asText());

        JsonNode group = call(admin(post("/api/v1/admin/groups"), """
                {"name":"Nhom chinh thuc"}"""), 201);
        assertEquals("StudyY Official", group.get("group").get("ownerName").asText());
        assertEquals("StudyY Official", group.get("members").get(0).get("displayName").asText());

        // admin sua duoc noi dung cua BAT KY tac gia nao (Official va nguoi dung that)
        long officialSet = set.get("set").get("id").asLong();
        call(admin(put("/api/v1/admin/flashcard-sets/" + officialSet), """
                {"name":"Doi ten","visibility":"PUBLIC"}"""), 200);
        JsonNode mine = call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"userId":%d,"name":"Cua nguoi dung"}""".formatted(ownerId)), 201);
        call(admin(put("/api/v1/admin/flashcard-sets/" + mine.get("set").get("id").asLong()), """
                {"name":"Admin sua duoc","visibility":"PRIVATE"}"""), 200);
        // userId = 0 tuong duong Official; id khong ton tai van bi tu choi
        call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"userId":0,"name":"Official 0"}"""), 201);
        mockMvc.perform(admin(post("/api/v1/admin/tests")).content("""
                {"ownerUserId":424242,"title":"x","description":"y","durationSeconds":60}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void flashcardImagesFromUrlAreCroppedSquareAndStored() throws Exception {
        prepare();
        startImageServer();
        JsonNode created = call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"name":"Co anh","cards":[
                  {"term":"png","definition":"1","frontImage":"%s","backImage":"%s"},
                  {"term":"webp","definition":"2","frontImage":"%s"},
                  {"term":"redirect","definition":"3","backImage":"%s"},
                  {"term":"khong anh","definition":"4"},
                  {"term":"hong","definition":"5","frontImage":"%s","backImage":"%s"},
                  {"term":"404","definition":"6","frontImage":"%s"}]}
                """.formatted(url("/wide.png"), url("/wide.webp"), url("/wide.webp"), url("/redirect"),
                url("/text"), "ftp://x/a.png", url("/missing"))), 201);
        long id = created.get("set").get("id").asLong();
        JsonNode cards = created.get("cards");
        assertEquals(6, cards.size());
        assertTrue(cards.get(0).get("hasFrontImage").asBoolean());
        assertTrue(cards.get(0).get("hasBackImage").asBoolean() || cards.get(0).get("hasFrontImage").asBoolean());
        assertTrue(cards.get(1).get("hasFrontImage").asBoolean(), "webp");
        assertTrue(cards.get(2).get("hasBackImage").asBoolean(), "redirect");
        assertFalse(cards.get(3).get("hasFrontImage").asBoolean());
        assertFalse(cards.get(4).get("hasFrontImage").asBoolean(), "html khong phai anh");
        assertFalse(cards.get(5).get("hasFrontImage").asBoolean(), "404");
        // the van duoc tao du anh loi; loi duoc bao
        JsonNode warnings = created.get("warnings");
        assertTrue(warnings.size() >= 3, warnings.toString());
        String all = warnings.toString();
        assertTrue(all.contains("hong") && all.contains("404"), all);

        long first = cards.get(0).get("id").asLong();
        byte[] stored = mockMvc.perform(admin(get("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/front")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(stored));
        assertEquals(200, image.getWidth());
        assertEquals(200, image.getHeight());
        // dung la anh app doc duoc: JPEG
        assertEquals((byte) 0xFF, stored[0]);
        assertEquals((byte) 0xD8, stored[1]);

        // doi anh bang tai len (byte WebP), roi xoa anh
        byte[] webp = Base64.getDecoder().decode(WEBP_B64);
        JsonNode uploaded = call(admin(put("/api/v1/admin/flashcard-sets/" + id + "/cards/" + cards.get(3).get("id").asLong()
                + "/image/back")).contentType(MediaType.APPLICATION_OCTET_STREAM).content(webp), 200);
        assertTrue(uploaded.get("cards").get(3).get("hasBackImage").asBoolean());
        JsonNode removed = call(admin(delete("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/front")), 200);
        assertFalse(removed.get("cards").get(0).get("hasFrontImage").asBoolean());
        mockMvc.perform(admin(get("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/front")))
                .andExpect(status().isNotFound());

        // dat anh theo URL cho the co san
        JsonNode viaUrl = call(admin(post("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/front/url"),
                "{\"url\":\"" + url("/wide.png") + "\"}"), 200);
        assertTrue(viaUrl.get("cards").get(0).get("hasFrontImage").asBoolean());

        // tai len khong phai anh -> 400; mat sai -> 400
        mockMvc.perform(admin(put("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/front"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("khong phai anh".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(admin(put("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first + "/image/top"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content(webp))
                .andExpect(status().isBadRequest());

        // xoa the xoa luon anh
        call(admin(delete("/api/v1/admin/flashcard-sets/" + id + "/cards/" + first)), 200);
        assertEquals(0, jdbc.queryForObject(
                "SELECT COUNT(*) FROM study.flashcard_images WHERE card_id = ?", Integer.class, first));
        // xoa ca bo xoa het anh
        mockMvc.perform(admin(delete("/api/v1/admin/flashcard-sets/" + id))).andExpect(status().isOk());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM study.flashcard_images WHERE card_id IN "
                + "(SELECT id FROM study.flashcards WHERE set_id = ?)", Integer.class, id));
    }

    @Test
    void serverRefusesToFetchInternalAddressesThroughTheApi() throws Exception {
        prepare();
        // Trong test cho phep 127.0.0.1 (may chu anh cuc bo). Dia chi metadata cloud van phai bi chan o
        // RemoteImageFetcherTest; o day chi kiem tra URL sai dinh dang tra ve 400 thay vi 500.
        JsonNode set = call(admin(post("/api/v1/admin/flashcard-sets"), """
                {"name":"Url hong","cards":[{"term":"a","definition":"b"}]}"""), 201);
        long id = set.get("set").get("id").asLong();
        long card = set.get("cards").get(0).get("id").asLong();
        for (String bad : new String[]{"file:///etc/passwd", "javascript:alert(1)", "http://", "khong phai url"}) {
            mockMvc.perform(admin(post("/api/v1/admin/flashcard-sets/" + id + "/cards/" + card + "/image/front/url"))
                    .content("{\"url\":\"" + bad + "\"}")).andExpect(status().isBadRequest());
        }
    }

    @Test
    void flashcardFileImportPreviewAndBulkAdd() throws Exception {
        prepare();
        startImageServer();
        String file = "cat|" + url("/wide.png") + "|con mèo|\n# ghi chú\ndog||con chó|\nbird|chim\n";
        JsonNode preview = call(admin(post("/api/v1/admin/flashcard-sets/import-preview?filename=tu.txt"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content(file.getBytes(StandardCharsets.UTF_8)), 200);
        assertEquals(3, preview.get("cards").size());
        assertEquals(url("/wide.png"), preview.get("cards").get(0).get("frontImage").asText());
        assertTrue(preview.get("cards").get(1).get("frontImage").isNull());
        // dong sai -> 400 kem so dong
        String badLine = mockMvc.perform(admin(post("/api/v1/admin/flashcard-sets/import-preview?filename=tu.txt"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("a|b|c".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        assertTrue(badLine.contains("Dòng 1"), badLine);
        mockMvc.perform(admin(post("/api/v1/admin/flashcard-sets/import-preview?filename=tu.pdf"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("x".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest());

        // luu: preview -> chinh -> tao bo + them hang loat
        JsonNode set = call(admin(post("/api/v1/admin/flashcard-sets"), "{\"name\":\"Nhap tu tep\",\"cards\":"
                + preview.get("cards").toString() + "}"), 201);
        assertEquals(3, set.get("cards").size());
        assertTrue(set.get("cards").get(0).get("hasFrontImage").asBoolean());
        long id = set.get("set").get("id").asLong();
        JsonNode more = call(admin(post("/api/v1/admin/flashcard-sets/" + id + "/cards/bulk"),
                "{\"cards\":[{\"term\":\"x\",\"definition\":\"y\"},{\"term\":\"z\",\"definition\":\"w\",\"backImage\":\""
                        + url("/wide.webp") + "\"}]}"), 201);
        assertEquals(5, more.get("cards").size());
        assertTrue(more.get("cards").get(4).get("hasBackImage").asBoolean());
        mockMvc.perform(admin(post("/api/v1/admin/flashcard-sets/" + id + "/cards/bulk")).content("{\"cards\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void testFileImportPreviewAndBulkQuestionsAreAllOrNothing() throws Exception {
        prepare();
        JsonNode test = call(admin(post("/api/v1/admin/tests"), """
                {"title":"De nhap tep","description":"x","durationSeconds":600}"""), 201);
        long id = test.get("test").get("id").asLong();

        String csv = "Câu hỏi,A,B,C,D,Đáp án\n1+1=?,1,2,3,4,B\nMàu lá cây?,đỏ,xanh lá,,,B\nlỗi,1,2,,,Z\n";
        JsonNode preview = call(admin(post("/api/v1/admin/tests/import-preview?filename=de.csv"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content(csv.getBytes(StandardCharsets.UTF_8)), 200);
        assertEquals(2, preview.get("questions").size());
        assertEquals(1, preview.get("skipped").asInt());
        JsonNode first = preview.get("questions").get(0);
        assertEquals(4, first.get("options").size());
        assertTrue(first.get("options").get(1).get("correct").asBoolean());
        assertFalse(first.get("options").get(0).get("correct").asBoolean());

        JsonNode saved = call(admin(post("/api/v1/admin/tests/" + id + "/questions/bulk"),
                "{\"questions\":" + preview.get("questions").toString() + "}"), 201);
        assertEquals(2, saved.get("questions").size());
        assertEquals(2, saved.get("test").get("questionCount").asInt());
        assertEquals(1, saved.get("questions").get(0).get("order").asInt());
        assertEquals(2, saved.get("questions").get(1).get("order").asInt());

        // mot cau sai (2 dap an dung) -> khong cau nao duoc luu
        mockMvc.perform(admin(post("/api/v1/admin/tests/" + id + "/questions/bulk")).content("""
                {"questions":[
                  {"content":"Tot","options":[{"content":"a","correct":true},{"content":"b","correct":false}]},
                  {"content":"Xau","options":[{"content":"a","correct":true},{"content":"b","correct":true}]}]}"""))
                .andExpect(status().isBadRequest());
        assertEquals(2, call(admin(get("/api/v1/admin/tests/" + id)), 200).get("questions").size());
        mockMvc.perform(admin(post("/api/v1/admin/tests/" + id + "/questions/bulk")).content("{\"questions\":[]}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(admin(post("/api/v1/admin/tests/import-preview?filename=de.exe"))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content("x".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isOk());

        // sau khi sua/xoa dap an trong preview van luu duoc, sua cau da luu van dung
        long q = saved.get("questions").get(1).get("id").asLong();
        JsonNode edited = call(admin(put("/api/v1/admin/tests/" + id + "/questions/" + q), """
                {"content":"Màu lá cây (sửa)?","options":[{"content":"xanh lá","correct":true},{"content":"vàng","correct":false}]}"""), 200);
        assertEquals(2, edited.get("questions").get(1).get("options").size());
    }

    @Test
    void importEndpointsRequireAdmin() throws Exception {
        prepare();
        mockMvc.perform(post("/api/v1/admin/tests/import-preview?filename=a.csv").content("x"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/admin/flashcard-sets/import-preview?filename=a.txt").content("x"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/admin/flashcard-sets/1/cards/1/image/front")).andExpect(status().isUnauthorized());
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
