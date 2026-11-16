package com.example.demo.controller;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Kiem tra anh xa URL cua proxy: ngoai {@code /study-sessions} con phai
 * chuyen tiep {@code /study-goals}, {@code /schedule-events} va
 * {@code /flashcards} sang Study Service.
 *
 * <p>Dung MockMvc standalone de kiem tra {@code @RequestMapping} that, khong
 * chi goi thang {@code forward()}.
 */
class StudyProxyRoutingTest {

    private static final String TOKEN = "routing-token";

    private HttpServer stub;
    private MockMvc mockMvc;
    private final List<Map<String, String>> received = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        received.clear();

        stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        stub.createContext("/", exchange -> {

            byte[] body = exchange.getRequestBody().readAllBytes();

            Map<String, String> record = new HashMap<>();
            record.put("method", exchange.getRequestMethod());
            record.put("path", exchange.getRequestURI().getPath());
            record.put("query", String.valueOf(exchange.getRequestURI().getQuery()));
            record.put("authorization",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            record.put("accept",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Accept")));
            record.put("contentType",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type")));
            record.put("bodyLength", String.valueOf(body.length));
            received.add(record);

            byte[] payload = "{\"success\":true,\"message\":\"ok\",\"data\":{}}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json;charset=UTF-8");
            exchange.sendResponseHeaders(200, payload.length);
            exchange.getResponseBody().write(payload);
            exchange.close();
        });
        stub.start();

        StudyProxyController controller = new StudyProxyController(
                "http://127.0.0.1:" + stub.getAddress().getPort(),
                2000,
                5000
        );
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @AfterEach
    void tearDown() {
        stub.stop(0);
    }

    @Test
    void forwardsStudyGoalsWithQueryAndToken() throws Exception {

        mockMvc.perform(get("/api/v1/study-goals?date=2026-11-17")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        Map<String, String> sent = only();
        assertEquals("GET", sent.get("method"));
        assertEquals("/api/v1/study-goals", sent.get("path"));
        assertEquals("date=2026-11-17", sent.get("query"));
        assertEquals("Bearer " + TOKEN, sent.get("authorization"));
    }

    @Test
    void forwardsScheduleEventsSubPathsAndDelete() throws Exception {

        mockMvc.perform(delete("/api/v1/schedule-events/3f1c0d2e")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        Map<String, String> sent = only();
        assertEquals("DELETE", sent.get("method"));
        assertEquals("/api/v1/schedule-events/3f1c0d2e", sent.get("path"));
    }

    @Test
    void forwardsFlashcardsPath() throws Exception {

        mockMvc.perform(post("/api/v1/flashcards/sets/7/results")
                        .contentType("application/json")
                        .content("{\"mastered\":3}")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        Map<String, String> sent = only();
        assertEquals("/api/v1/flashcards/sets/7/results", sent.get("path"));
        assertTrue(sent.get("contentType").startsWith("application/json"));
    }

    /** Xuat .ics: client xin text/calendar, proxy khong duoc ep thanh JSON. */
    @Test
    void forwardsClientAcceptHeaderForIcsExport() throws Exception {

        mockMvc.perform(get("/api/v1/schedule-events/export.ics")
                        .header("Accept", "text/calendar")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        assertEquals("text/calendar", only().get("accept"));
    }

    @Test
    void stillDefaultsToJsonWhenClientSendsNoAccept() throws Exception {

        mockMvc.perform(get("/api/v1/study-goals")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        assertEquals("application/json", only().get("accept"));
    }

    /**
     * Nhap file: app gui file tho lam body, ten file nam o query. Proxy chi
     * chuyen tiep byte[] nen khong dung multipart.
     */
    @Test
    void forwardsRawFileBodyWithFilenameQuery() throws Exception {

        String ics = "BEGIN:VCALENDAR\r\nEND:VCALENDAR\r\n";

        mockMvc.perform(post("/api/v1/schedule-events/import?filename=week.ics")
                        .contentType("text/calendar")
                        .content(ics.getBytes(StandardCharsets.UTF_8))
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isOk());

        Map<String, String> sent = only();
        assertEquals("/api/v1/schedule-events/import", sent.get("path"));
        assertEquals("filename=week.ics", sent.get("query"));
        assertTrue(sent.get("contentType").startsWith("text/calendar"));
        assertEquals(String.valueOf(ics.length()), sent.get("bodyLength"));
    }

    @Test
    void doesNotForwardUnknownPrefix() throws Exception {

        mockMvc.perform(get("/api/v1/something-else")
                        .header("Authorization", "Bearer " + TOKEN))
                .andExpect(status().isNotFound());

        assertEquals(0, received.size());
    }

    private Map<String, String> only() {
        assertEquals(1, received.size(), "Study Service phai nhan dung 1 request");
        return received.get(0);
    }
}
