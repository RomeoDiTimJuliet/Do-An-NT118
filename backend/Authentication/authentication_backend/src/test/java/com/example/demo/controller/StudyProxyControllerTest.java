package com.example.demo.controller;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu {@link StudyProxyController} voi mot Study Service gia
 * (JDK {@link HttpServer}, khong can Spring context).
 *
 * <p>Test nay bat hai loi de xay ra nhat khi viet proxy:
 * <ul>
 *   <li>Bo mat header {@code Authorization} — Study Service xac thuc lai
 *       bang cach goi {@code /auth/me} voi chinh token do, nen thieu header
 *       la moi request 401.</li>
 *   <li>Parse envelope roi dung lai — lam mat truong moi them o Study
 *       Service.</li>
 * </ul>
 */
class StudyProxyControllerTest {

    private static final String TOKEN = "test-access-token";

    private HttpServer stub;
    private StudyProxyController controller;

    /** Request ma stub da nhan. */
    private final List<Map<String, String>> received = new ArrayList<>();

    /** Response ma stub se tra. */
    private final Map<String, String> next = new HashMap<>();

    @BeforeEach
    void setUp() throws IOException {
        received.clear();
        resetNext();

        stub = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        stub.createContext("/", exchange -> {

            String body = readBody(exchange.getRequestBody());

            Map<String, String> record = new HashMap<>();
            record.put("method", exchange.getRequestMethod());
            record.put("path", exchange.getRequestURI().getPath());
            record.put("query", String.valueOf(exchange.getRequestURI().getQuery()));
            record.put("authorization",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
            record.put("contentType",
                    String.valueOf(exchange.getRequestHeaders().getFirst("Content-Type")));
            record.put("body", body);
            received.add(record);

            int status = Integer.parseInt(next.get("status"));
            byte[] payload = next.get("body").getBytes(StandardCharsets.UTF_8);

            if (status == 204) {
                exchange.sendResponseHeaders(204, -1);
            } else {
                exchange.getResponseHeaders().set("Content-Type",
                        next.get("contentType"));
                exchange.sendResponseHeaders(status, payload.length);
                exchange.getResponseBody().write(payload);
            }
            exchange.close();
        });
        stub.start();

        controller = new StudyProxyController(
                "http://127.0.0.1:" + stub.getAddress().getPort(),
                2000,
                5000
        );
    }

    @AfterEach
    void tearDown() {
        stub.stop(0);
    }

    // ------------------------------------------------------------- chuyen tiep

    @Test
    void forwardsMethodPathAndBearerToken() throws Exception {

        ResponseEntity<byte[]> response = controller.forward(
                request("GET", "/api/v1/study-sessions/active"));

        assertEquals(HttpStatus.OK, response.getStatusCode());

        Map<String, String> sent = only();

        assertEquals("GET", sent.get("method"));
        assertEquals("/api/v1/study-sessions/active", sent.get("path"));
        assertEquals(
                "Bearer " + TOKEN,
                sent.get("authorization"),
                "Study Service xác thực bằng chính token này; đổi hay bỏ là 401"
        );
    }

    @Test
    void forwardsPathVariablesAndQueryString() throws Exception {

        MockHttpServletRequest request = request(
                "POST",
                "/api/v1/study-sessions/41/face-down"
        );
        request.setQueryString("tz=Asia%2FHo_Chi_Minh");

        controller.forward(request);

        Map<String, String> sent = only();

        assertEquals("/api/v1/study-sessions/41/face-down", sent.get("path"));
        // Query duoc chuyen tiep; mot so client HTTP chuan hoa lai dau '/'
        // trong gia tri (Asia%2F... -> Asia/...), gia tri van nguyen nghia.
        assertEquals("tz=Asia/Ho_Chi_Minh", sent.get("query"));
    }

    @Test
    void forwardsJsonBodyAndContentType() throws Exception {

        MockHttpServletRequest request = request("POST", "/api/v1/study-sessions/start");
        request.setContentType("application/json");

        request.setContent("{\"activityType\":\"OUTSIDE_STUDY\"}".getBytes(StandardCharsets.UTF_8));

        controller.forward(request);

        Map<String, String> sent = only();

        assertEquals("{\"activityType\":\"OUTSIDE_STUDY\"}", sent.get("body"));
        assertTrue(sent.get("contentType").startsWith("application/json"));
    }

    @Test
    void oversizedBodyIsRejectedWithoutReachingStudyService() throws Exception {

        MockHttpServletRequest request = request("POST", "/api/v1/flashcards/sets");
        request.setContentType("application/json");
        request.setContent(new byte[StudyProxyController.DEFAULT_BODY_LIMIT + 1]);

        ResponseEntity<byte[]> response = controller.forward(request);

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
        assertTrue(received.isEmpty(), "Study Service không được nhận request quá lớn");
    }

    @Test
    void importRouteAllowsLargerBodyThanOtherRoutes() throws Exception {

        MockHttpServletRequest ok = request("POST", "/api/v1/flashcards/sets/import");
        ok.setContent(new byte[StudyProxyController.DEFAULT_BODY_LIMIT + 1]);

        assertEquals(HttpStatus.OK, controller.forward(ok).getStatusCode());

        MockHttpServletRequest tooBig = request("POST", "/api/v1/flashcards/sets/import");
        tooBig.setContent(new byte[StudyProxyController.IMPORT_BODY_LIMIT + 1]);

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, controller.forward(tooBig).getStatusCode());
    }

    @Test
    void imageRouteAllowsOneMegabyteButNoMore() throws Exception {

        MockHttpServletRequest ok = request("PUT", "/api/v1/flashcards/cards/7/images/front");
        ok.setContent(new byte[StudyProxyController.DEFAULT_BODY_LIMIT + 1]);

        assertEquals(HttpStatus.OK, controller.forward(ok).getStatusCode());

        MockHttpServletRequest tooBig = request("PUT", "/api/v1/flashcards/cards/7/images/back");
        tooBig.setContent(new byte[StudyProxyController.IMAGE_BODY_LIMIT + 1]);

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, controller.forward(tooBig).getStatusCode());
    }

    @Test
    void largeBodyIsRejectedOnNonImageCardRoutes() throws Exception {

        MockHttpServletRequest request = request("PUT", "/api/v1/flashcards/cards/7");
        request.setContent(new byte[StudyProxyController.DEFAULT_BODY_LIMIT + 1]);

        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, controller.forward(request).getStatusCode());
    }

    @Test
    void responseIsPassedThroughByteForByte() throws Exception {

        next.put("body", """
                {"success":true,"message":"ok","data":{"sessionId":41,
                "status":"STUDYING","totalActiveSeconds":900,
                "futureField":"keep-me"}}
                """);

        ResponseEntity<byte[]> response = controller.forward(
                request("GET", "/api/v1/study-sessions/active"));

        assertNotNull(response.getBody());
        String body = new String(response.getBody(), StandardCharsets.UTF_8);

        // Khong parse roi dung lai: truong la cua Study Service phai di qua
        // nguyen ven, neu khong moi lan them field phai sua ca auth service.
        assertTrue(body.contains("\"futureField\":\"keep-me\""));
        assertTrue(body.contains("\"totalActiveSeconds\":900"));
        assertNotNull(response.getHeaders().getContentType());
    }

    @Test
    void noContentProducesBodylessResponse() throws Exception {

        next.put("status", "204");
        next.put("body", "");

        ResponseEntity<byte[]> response = controller.forward(
                request("GET", "/api/v1/study-sessions/active"));

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertNull(response.getBody());
    }

    // --------------------------------------------------------------- loi

    @Test
    void studyErrorStatusAndMessageAreForwarded() throws Exception {

        next.put("status", "409");
        next.put("body", "{\"success\":false,"
                + "\"message\":\"Phiên học hiện không ở trạng thái STUDYING\","
                + "\"data\":null}");

        ResponseEntity<byte[]> response = controller.forward(
                request("POST", "/api/v1/study-sessions/41/pick-up"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertTrue(new String(response.getBody(), StandardCharsets.UTF_8)
                .contains("không ở trạng thái STUDYING"));
    }

    @Test
    void unauthorizedFromStudyServiceIsNotMaskedAsSuccess() throws Exception {

        next.put("status", "401");
        next.put("body", "{\"success\":false,\"message\":\"Chưa được xác thực\",\"data\":null}");

        ResponseEntity<byte[]> response = controller.forward(
                request("GET", "/api/v1/study-sessions/active"));

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
    }

    /**
     * Study Service chet khong duoc bien thanh 500 khong co envelope: app se
     * hien sai thong bao va khong biet co nen thu lai hay khong.
     */
    @Test
    void deadStudyServiceReturnsServiceUnavailableEnvelope() throws Exception {

        StudyProxyController offline = new StudyProxyController(
                "http://127.0.0.1:1",
                200,
                300
        );

        ResponseEntity<byte[]> response = offline.forward(
                request("GET", "/api/v1/study-sessions/active"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertNotNull(response.getBody());

        String body = new String(response.getBody(), StandardCharsets.UTF_8);

        assertTrue(body.contains("\"success\":false"));
        assertTrue(body.contains("\"data\":null"));
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
    }

    // ---------------------------------------------------------------- helper

    private static MockHttpServletRequest request(String method, String uri) {

        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.addHeader("Authorization", "Bearer " + TOKEN);
        return request;
    }

    private Map<String, String> only() {

        assertEquals(1, received.size(), "Study Service phải nhận đúng 1 request");
        return received.get(0);
    }

    private void resetNext() {

        next.clear();
        next.put("status", "200");
        next.put("contentType", "application/json;charset=UTF-8");
        next.put("body", "{\"success\":true,\"message\":\"ok\",\"data\":{}}");
    }

    private static String readBody(InputStream stream) throws IOException {

        byte[] bytes = stream.readAllBytes();
        return bytes.length == 0 ? "" : new String(bytes, StandardCharsets.UTF_8);
    }
}
