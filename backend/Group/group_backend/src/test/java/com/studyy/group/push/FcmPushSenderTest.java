package com.studyy.group.push;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Máy chủ giả đóng vai Google OAuth + FCM: kiểm tra JWT ký đúng và tin gửi đúng dạng. */
class FcmPushSenderTest {

    @TempDir
    Path dir;

    private HttpServer server;
    private String base;
    private final List<String> tokenRequests = new CopyOnWriteArrayList<>();
    private final List<String> sendRequests = new CopyOnWriteArrayList<>();
    private final List<String> sendAuth = new CopyOnWriteArrayList<>();
    private volatile int sendStatus = 200;
    private KeyPair pair;

    @BeforeEach
    void start() throws Exception {
        pair = KeyPairGenerator.getInstance("RSA").generateKeyPair();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/token", ex -> {
            tokenRequests.add(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] out = "{\"access_token\":\"fake-access\",\"expires_in\":3600}".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().add("Content-Type", "application/json");
            ex.sendResponseHeaders(200, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.createContext("/v1/projects/", ex -> {
            sendRequests.add(ex.getRequestURI().getPath() + " "
                    + new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            sendAuth.add(ex.getRequestHeaders().getFirst("Authorization"));
            String token = sendRequests.get(sendRequests.size() - 1);
            int status = token.contains("dead-token") ? 404 : sendStatus;
            ex.sendResponseHeaders(status, -1);
            ex.close();
        });
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private Path credentials() throws Exception {
        String pem = "-----BEGIN PRIVATE KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(pair.getPrivate().getEncoded())
                + "\n-----END PRIVATE KEY-----\n";
        String json = "{\"project_id\":\"proj-1\",\"client_email\":\"svc@proj-1.iam.gserviceaccount.com\","
                + "\"token_uri\":\"" + base + "/token\",\"private_key\":\""
                + pem.replace("\n", "\\n") + "\"}";
        Path file = dir.resolve("sa.json");
        Files.writeString(file, json);
        return file;
    }

    @Test
    void disabledWithoutCredentialsAndSendsNothing() {
        FcmPushSender sender = new FcmPushSender("", base);
        assertFalse(sender.enabled());
        assertTrue(sender.send(List.of("t1"), Map.of("type", "x")).isEmpty());
        assertTrue(sendRequests.isEmpty());
    }

    @Test
    void unreadableCredentialsDisablePushInsteadOfCrashing() {
        FcmPushSender sender = new FcmPushSender(dir.resolve("missing.json").toString(), base);
        assertFalse(sender.enabled());
    }

    @Test
    void exchangesSignedJwtThenSendsDataMessagePerToken() throws Exception {
        FcmPushSender sender = new FcmPushSender(credentials().toString(), base);
        assertTrue(sender.enabled());

        List<String> invalid = sender.send(List.of("tok-a", "tok-b"), Map.of("type", "group_call", "groupId", "7"));

        assertTrue(invalid.isEmpty());
        assertEquals(1, tokenRequests.size(), "access token được dùng lại cho cả lô");
        String form = tokenRequests.get(0);
        assertTrue(form.contains("grant_type=urn%3Aietf%3Aparams%3Aoauth%3Agrant-type%3Ajwt-bearer"));

        String assertion = form.substring(form.indexOf("assertion=") + "assertion=".length());
        String[] parts = assertion.split("\\.");
        assertEquals(3, parts.length);
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        assertTrue(payload.contains("\"iss\":\"svc@proj-1.iam.gserviceaccount.com\""), payload);
        assertTrue(payload.contains("\"scope\":\"https://www.googleapis.com/auth/firebase.messaging\""), payload);
        assertTrue(payload.matches(".*\"aud\":\"" + java.util.regex.Pattern.quote(base + "/token") + "\".*"),
                "Google yêu cầu aud là chuỗi token_uri: " + payload);

        java.security.Signature verify = java.security.Signature.getInstance("SHA256withRSA");
        verify.initVerify(pair.getPublic());
        verify.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
        assertTrue(verify.verify(Base64.getUrlDecoder().decode(parts[2])), "chữ ký RS256 phải đúng");

        assertEquals(2, sendRequests.size());
        assertTrue(sendRequests.get(0).startsWith("/v1/projects/proj-1/messages:send "));
        assertTrue(sendRequests.get(0).contains("\"token\":\"tok-a\""));
        assertTrue(sendRequests.get(0).contains("\"type\":\"group_call\""));
        assertFalse(sendRequests.get(0).contains("\"notification\""), "chỉ gửi data message");
        assertEquals("Bearer fake-access", sendAuth.get(0));
    }

    @Test
    void reportsTokensFcmRejectedAsDead() throws Exception {
        FcmPushSender sender = new FcmPushSender(credentials().toString(), base);

        List<String> invalid = sender.send(List.of("good-token", "dead-token"), Map.of("type", "x"));

        assertEquals(List.of("dead-token"), invalid);
    }

    @Test
    void serverErrorsDoNotDropTokens() throws Exception {
        sendStatus = 503;
        FcmPushSender sender = new FcmPushSender(credentials().toString(), base);

        assertTrue(sender.send(List.of("tok"), Map.of("type", "x")).isEmpty());
    }
}
