package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.data.model.AuthSession;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Kiem thu {@link ApiClient} bang {@link MockWebServer}: khong can emulator,
 * khong goi mang that, va kiem tra duoc ca phan refresh token.
 */
public class ApiClientTest {

    private MockWebServer server;
    private FakeTokenStore tokenStore;
    private ApiClient client;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        tokenStore = new FakeTokenStore();
        HttpUrl baseUrl = server.url("/api/v1");
        client = ApiClient.create(baseUrl, tokenStore);
        ApiClient.setInstanceForTest(client);
    }

    @After
    public void tearDown() throws Exception {
        ApiClient.setInstanceForTest(null);
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // MockWebServer có thể không đóng được khi test timeout cố ý để
            // body delay treo kết nối. Không ảnh hưởng kết quả test.
        }
    }

    // ------------------------------------------------------------- happy path

    @Test
    public void successfulCallParsesEnvelope() throws Exception {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"Xác thực thành công\","
                        + "\"data\":{\"id\":12,\"phoneNumber\":\"0901234567\",\"hasPassword\":true}}"));

        String value = client.execute(new ApiCall<>("GET", "auth/me", null,
                data -> data.getString("phoneNumber"), true));

        assertEquals("0901234567", value);
        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/me", request.getPath());
        assertEquals("GET", request.getMethod());
    }

    @Test
    public void sendsJsonContentTypeAndUserAgent() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"ok\":1}}"));

        client.execute(new ApiCall<>("POST", "auth/login", new JSONObject().put("phoneNumber", "0901234567"),
                data -> data.getInt("ok"), false));

        RecordedRequest request = server.takeRequest();
        assertTrue(request.getHeader("Content-Type").startsWith("application/json"));
        assertEquals("StudyY-Android", request.getHeader("User-Agent"));
        assertEquals("application/json", request.getHeader("Accept"));
    }

    @Test
    public void sendsBearerTokenOnAuthenticatedEndpoint() throws Exception {
        tokenStore.accessToken = "abc123";
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"id\":1}}"));

        client.execute(new ApiCall<>("GET", "auth/me", null, data -> data.getInt("id"), true));

        RecordedRequest request = server.takeRequest();
        assertEquals("Bearer abc123", request.getHeader("Authorization"));
    }

    @Test
    public void doesNotSendAuthorizationOnPublicEndpointEvenWhenLoggedIn() throws Exception {
        tokenStore.accessToken = "abc123";
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"id\":1}}"));

        client.execute(new ApiCall<>("POST", "auth/login", new JSONObject(),
                data -> data.getInt("id"), false));

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void voidEndpointAcceptsNullData() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"Đăng xuất thành công\",\"data\":null}"));

        assertNull(client.execute(new ApiCall<>("POST", "auth/logout", new JSONObject(), null, true)));
    }

    @Test
    public void emptyBodyIsAcceptedForVoidEndpoint() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        assertNull(client.execute(new ApiCall<>("POST", "auth/logout", new JSONObject(), null, true)));
    }

    // ---------------------------------------------------------- error mapping

    @Test
    public void httpErrorKeepsBackendMessage() {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"success\":false,\"message\":\"Số điện thoại đã được đăng ký\",\"data\":null}"));

        try {
            client.execute(new ApiCall<>("POST", "auth/register", new JSONObject(),
                    data -> data, false));
            fail("Phải ném ApiException");
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.VALIDATION, e.getKind());
            assertEquals(400, e.getHttpStatus());
            assertEquals("Số điện thoại đã được đăng ký", e.getUserMessage());
        }
    }

    @Test
    public void forbiddenAccountsAreDistinguishableFromUnauthorized() {
        server.enqueue(new MockResponse().setResponseCode(403)
                .setBody("{\"success\":false,\"message\":\"Số điện thoại chưa được xác minh\"}"));

        try {
            client.execute(new ApiCall<>("POST", "auth/login", new JSONObject(),
                    data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.FORBIDDEN, e.getKind());
            assertEquals("Số điện thoại chưa được xác minh", e.getUserMessage());
        }
    }

    @Test
    public void rateLimitIsReported() {
        server.enqueue(new MockResponse().setResponseCode(429)
                .setBody("{\"success\":false,\"message\":\"Bạn đã nhập sai quá số lần cho phép\"}"));

        try {
            client.execute(new ApiCall<>("POST", "auth/totp/confirm", new JSONObject(),
                    data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.RATE_LIMIT, e.getKind());
        }
    }

    @Test
    public void errorBodyWithoutEnvelopeStillYieldsMessage() {
        server.enqueue(new MockResponse().setResponseCode(500).setBody("<html>Internal</html>"));

        try {
            client.execute(new ApiCall<>("GET", "health", null, data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.SERVER, e.getKind());
            assertFalse(e.getUserMessage().isEmpty());
        }
    }

    @Test
    public void successFalseOnHttp200IsTreatedAsFailure() {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":false,\"message\":\"Tài khoản đã bị khóa\",\"data\":null}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException e) {
            assertEquals("Tài khoản đã bị khóa", e.getUserMessage());
        }
    }

    @Test
    public void malformedJsonIsParseError() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("day khong phai json"));

        try {
            client.execute(new ApiCall<>("GET", "health", null, data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
        }
    }

    @Test
    public void missingDataForTypedEndpointIsParseError() {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":null}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
        }
    }

    @Test
    public void unparseableDataIsParseError() {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"id\":\"not-a-number\"}}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null,
                    data -> data.getLong("id"), true));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
        }
    }

    @Test
    public void connectionFailureIsNetworkError() throws Exception {
        server.shutdown();

        try {
            client.execute(new ApiCall<>("GET", "health", null, data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.NETWORK, e.getKind());
            assertEquals(0, e.getHttpStatus());
            assertTrue(e.isRetryable());
        }
    }

    @Test
    public void timedOutServerIsReportedAsTimeout() throws Exception {
        MockWebServer slowServer = new MockWebServer();
        slowServer.start();
        try {
            ApiClient fastClient = ApiClient.create(
                    slowServer.url("/api/v1"),
                    tokenStore,
                    new OkHttpClient.Builder()
                            .readTimeout(1, TimeUnit.SECONDS)
                            .callTimeout(2, TimeUnit.SECONDS)
                            .build()
            );

            slowServer.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody("{\"success\":true,\"data\":{\"ok\":1}}")
                    .setBodyDelay(6, TimeUnit.SECONDS));

            try {
                fastClient.execute(new ApiCall<>("GET", "health", null, data -> data.getInt("ok"), false));
                fail("Phải ném ApiException do quá thời gian chờ");
            } catch (ApiException e) {
                assertEquals(ApiException.Kind.TIMEOUT, e.getKind());
                assertTrue(e.isRetryable());
            }
        } finally {
            try {
                slowServer.shutdown();
            } catch (IOException ignored) {
                // Server co body delay co y treo ket noi; bo qua loi dong server.
            }
        }
    }

    // ---------------------------------------------------------------- refresh

    @Test
    public void refreshesAndRetriesOnceOnUnauthorized() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        // Lan goi dau: 401.
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Access Token không hợp lệ hoặc đã hết hạn\"}"));
        // Refresh: cap token moi.
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"accessToken\":\"new\","
                        + "\"refreshToken\":\"refresh-2\",\"tokenType\":\"Bearer\","
                        + "\"expiresInSeconds\":900}}"));
        // Retry voi token moi: thanh cong.
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"id\":12}}"));

        Integer id = client.execute(new ApiCall<>("GET", "auth/me", null,
                data -> data.getInt("id"), true));

        assertEquals(Integer.valueOf(12), id);
        assertEquals("new", tokenStore.accessToken);
        assertEquals("refresh-2", tokenStore.refreshToken);

        RecordedRequest first = server.takeRequest();
        assertEquals("Bearer old", first.getHeader("Authorization"));

        RecordedRequest refresh = server.takeRequest();
        assertEquals("/api/v1/auth/refresh", refresh.getPath());
        assertNull("Refresh không được gửi kèm Authorization", refresh.getHeader("Authorization"));
        assertTrue(refresh.getBody().readUtf8().contains("refresh-1"));

        RecordedRequest retry = server.takeRequest();
        assertEquals("Bearer new", retry.getHeader("Authorization"));
    }

    @Test
    public void refreshesOnlyOnceEvenWithManyConcurrentUnauthorized() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        for (int i = 0; i < 3; i++) {
            server.enqueue(new MockResponse().setResponseCode(401)
                    .setBody("{\"success\":false,\"message\":\"hết hạn\"}"));
        }
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"accessToken\":\"new\","
                        + "\"refreshToken\":\"refresh-2\",\"expiresInSeconds\":900}}"));

        final List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());
        Thread[] threads = new Thread[3];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
                } catch (Throwable t) {
                    failures.add(t);
                }
            });
        }
        for (Thread thread : threads) {
            thread.start();
        }
        for (Thread thread : threads) {
            thread.join(TimeUnit.SECONDS.toMillis(20));
        }

        // Server chi nhan dung mot request /auth/refresh.
        int refreshCalls = 0;
        RecordedRequest request;
        while ((request = server.takeRequest(1, TimeUnit.SECONDS)) != null) {
            if ("/api/v1/auth/refresh".equals(request.getPath())) {
                refreshCalls++;
            }
        }
        assertEquals("Refresh phải là single-flight", 1, refreshCalls);
        assertEquals("new", tokenStore.accessToken);
    }

    @Test
    public void failedRefreshClearsSessionAndReportsUnauthorized() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"access hết hạn\"}"));
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Refresh Token không hợp lệ hoặc đã hết hạn\"}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertTrue("Phiên phải bị xoá khi server từ chối refresh token", tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    /**
     * Mất mạng khi refresh không có nghĩa là phiên đã chết: xoá token lúc này
     * sẽ đăng xuất người dùng oan chỉ vì wifi chập chờn.
     */
    @Test
    public void transientRefreshFailureDoesNotClearSession() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"access hết hạn\"}"));
        // /auth/refresh trả 503: lỗi phía server, còn thử lại được.
        server.enqueue(new MockResponse().setResponseCode(503)
                .setBody("{\"success\":false,\"message\":\"Service Unavailable\"}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail("Phải báo lỗi tạm thời để UI cho người dùng thử lại");
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.NETWORK, e.getKind());
            assertTrue(e.isRetryable());
        }

        assertFalse("Không được xoá phiên khi lỗi chỉ là tạm thời", tokenStore.cleared);
        assertEquals("old", tokenStore.accessToken);
        assertEquals("refresh-1", tokenStore.refreshToken);
    }

    @Test
    public void refreshSucceededButRetryStillUnauthorizedClearsSession() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"hết hạn\"}"));
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"accessToken\":\"new\","
                        + "\"refreshToken\":\"refresh-2\",\"expiresInSeconds\":900}}"));
        // Token mới cũng bị từ chối: phiên đã bị thu hồi ở server.
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Access Token không hợp lệ\"}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertTrue("Token mới cũng bị từ chối thì phiên thật sự đã chết", tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    @Test
    public void unauthorizedWithoutRefreshTokenDoesNotCallRefresh() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = null;

        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"hết hạn\"}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertEquals("Không được gọi refresh khi không có refresh token", 1, server.getRequestCount());
    }

    @Test
    public void publicEndpointWith401DoesNotTriggerRefresh() throws Exception {
        // Sai mật khẩu: 401 nhưng không phải token hết hạn.
        tokenStore.accessToken = null;
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Số điện thoại hoặc mật khẩu không chính xác\"}"));

        try {
            client.execute(new ApiCall<>("POST", "auth/login", new JSONObject(),
                    data -> data, false));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
            assertEquals("Số điện thoại hoặc mật khẩu không chính xác", e.getUserMessage());
        }

        assertEquals(1, server.getRequestCount());
        assertFalse(tokenStore.cleared);
    }

    @Test
    public void authorizationHeaderIsAbsentWhenNotLoggedIn() throws Exception {
        tokenStore.accessToken = null;
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Chưa được xác thực\"}"));

        try {
            client.execute(new ApiCall<>("GET", "auth/me", null, data -> data, true));
            fail();
        } catch (ApiException ignored) {
            // mong doi
        }

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    // ------------------------------------------------------------------ base url

    @Test
    public void baseUrlWithoutTrailingSlashStillProducesSingleSlash() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"ok\":1}}"));

        client.execute(new ApiCall<>("GET", "health", null, data -> data.getInt("ok"), false));

        assertEquals("/api/v1/health", server.takeRequest().getPath());
    }

    // --------------------------------------------------------------- test double

    /** Token store in-memory, thay cho SharedPreferences tren JVM. */
    static final class FakeTokenStore implements TokenStore {
        @Nullable String accessToken;
        @Nullable String refreshToken;
        boolean cleared;

        @Override
        @Nullable
        public String getAccessToken() {
            return accessToken;
        }

        @Override
        @Nullable
        public String getRefreshToken() {
            return refreshToken;
        }

        @Override
        public void saveSession(@NonNull AuthSession session) {
            accessToken = session.getAccessToken();
            refreshToken = session.getRefreshToken();
            cleared = false;
        }

        @Override
        public void clear() {
            accessToken = null;
            refreshToken = null;
            cleared = true;
        }

        @Override
        public boolean isLoggedIn() {
            return accessToken != null;
        }
    }
}
