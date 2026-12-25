package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.LoginBody;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.User;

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
 * Kiểm thử {@link ApiClient} (Retrofit + Gson) bằng {@link MockWebServer}:
 * không cần emulator, không gọi mạng thật, và kiểm tra được cả phần refresh
 * token — phần dễ sai nhất của tầng network.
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
    public void tearDown() {
        ApiClient.setSessionExpiredListener(null);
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
        server.enqueue(ok("{\"id\":12,\"phoneNumber\":\"0901234567\",\"hasPassword\":true}"));

        User user = client.execute(callMe());

        assertEquals(12L, user.getId());
        assertEquals("0901234567", user.getPhoneNumber());

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/me", request.getPath());
        assertEquals("GET", request.getMethod());
    }

    @Test
    public void sendsJsonContentTypeAndUserAgent() throws Exception {
        server.enqueue(ok("{\"accessToken\":\"a\",\"refreshToken\":\"b\"}"));

        client.execute(call("auth/login", false, true,
                () -> client.rawApi().login(LoginBody.byPhone("0901234567", "x"))));

        RecordedRequest request = server.takeRequest();
        assertTrue(request.getHeader("Content-Type").startsWith("application/json"));
        assertEquals("StudyY-Android", request.getHeader("User-Agent"));
        assertEquals("application/json", request.getHeader("Accept"));
        assertEquals("POST", request.getMethod());
    }

    @Test
    public void sendsBearerTokenOnAuthenticatedEndpoint() throws Exception {
        tokenStore.accessToken = "abc123";
        server.enqueue(ok("{\"id\":1}"));

        client.execute(callMe());

        assertEquals("Bearer abc123", server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void doesNotSendAuthorizationOnPublicEndpointEvenWhenLoggedIn() throws Exception {
        tokenStore.accessToken = "abc123";
        server.enqueue(ok("{\"accessToken\":\"a\",\"refreshToken\":\"b\"}"));

        client.execute(call("auth/login", false, true,
                () -> client.rawApi().login(LoginBody.byPhone("0901234567", "x"))));

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    @Test
    public void voidEndpointAcceptsNullData() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"Đăng xuất thành công\",\"data\":null}"));

        assertNull(client.execute(call("auth/logout", false, false,
                () -> client.rawApi().logout(
                        new com.doan.studyy.core.network.body.RefreshTokenBody("r1")))));
    }

    @Test
    public void emptyBodyIsAcceptedForVoidEndpoint() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        assertNull(client.execute(call("auth/logout", false, false,
                () -> client.rawApi().logout(
                        new com.doan.studyy.core.network.body.RefreshTokenBody("r1")))));
    }

    // ---------------------------------------------------------- error mapping

    @Test
    public void httpErrorKeepsBackendMessage() {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"success\":false,\"message\":\"Số điện thoại đã được đăng ký\",\"data\":null}"));

        try {
            client.execute(callMe());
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
            client.execute(call("auth/login", false, true,
                    () -> client.rawApi().login(LoginBody.byPhone("0901234567", "x"))));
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
            client.execute(call("auth/totp/confirm", false, true,
                    () -> client.rawApi().confirmTotp(
                            new com.doan.studyy.core.network.body.TotpConfirmBody("0901234567", "123456"))));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.RATE_LIMIT, e.getKind());
        }
    }

    @Test
    public void errorBodyWithoutEnvelopeStillYieldsMessage() {
        server.enqueue(new MockResponse().setResponseCode(500).setBody("<html>Internal</html>"));

        try {
            client.execute(call("health", false, true, client.rawApi()::health));
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.SERVER, e.getKind());
            assertFalse(e.getUserMessage().isEmpty());
            assertEquals("Máy chủ đang gặp sự cố. Vui lòng thử lại sau.", e.getUserMessage());
        }
    }

    @Test
    public void successFalseOnHttp200IsTreatedAsFailure() {
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":false,\"message\":\"Tài khoản đã bị khóa\",\"data\":null}"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals("Tài khoản đã bị khóa", e.getUserMessage());
        }
    }

    @Test
    public void malformedJsonIsParseError() {
        server.enqueue(new MockResponse().setResponseCode(200).setBody("day khong phai json"));

        try {
            client.execute(call("health", false, true, client.rawApi()::health));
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
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
        }
    }

    @Test
    public void unparseableDataIsParseErrorInsteadOfCrash() {
        // "id" phải là số nhưng server trả chuỗi: Gson ném JsonSyntaxException
        // ngay trong Retrofit converter, không phải IOException.
        server.enqueue(new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"data\":{\"id\":\"khong-phai-so\"}}"));

        try {
            client.execute(callMe());
            fail("Không được để JsonSyntaxException thoát ra UI");
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
        }
    }

    @Test
    public void connectionFailureIsNetworkError() {
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // đã đóng ở tearDown
        }

        try {
            client.execute(call("health", false, true, client.rawApi()::health));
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
                    .setBody("{\"status\":\"UP\"}")
                    .setBodyDelay(6, TimeUnit.SECONDS));

            try {
                fastClient.execute(call("health", false, true, fastClient.rawApi()::health));
                fail("Phải ném ApiException do quá thời gian chờ");
            } catch (ApiException e) {
                assertEquals(ApiException.Kind.TIMEOUT, e.getKind());
                assertTrue(e.isRetryable());
            }
        } finally {
            try {
                slowServer.shutdown();
            } catch (IOException ignored) {
                // Server có body delay cố ý treo kết nối; bỏ qua lỗi đóng server.
            }
        }
    }

    // ---------------------------------------------------------- 204 cho study

    @Test
    public void noContentEndpointReturnsNullInsteadOfError() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(204));

        assertNull(client.execute(call("GET study-sessions/active", true, false,
                client.rawApi()::activeStudySession)));
    }

    @Test
    public void studyEndpointsUseTheSameBearerToken() throws Exception {
        tokenStore.accessToken = "study-token";
        server.enqueue(new MockResponse().setResponseCode(204));

        client.execute(call("GET study-sessions/active", true, false,
                client.rawApi()::activeStudySession));

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/study-sessions/active", request.getPath());
        assertEquals("Bearer study-token", request.getHeader("Authorization"));
    }

    // ---------------------------------------------------------------- refresh

    @Test
    public void refreshesAndRetriesOnceOnUnauthorized() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        // Lần gọi đầu: 401.
        server.enqueue(unauthorized("Access Token không hợp lệ hoặc đã hết hạn"));
        // Refresh: cấp token mới.
        server.enqueue(ok("{\"accessToken\":\"new\",\"refreshToken\":\"refresh-2\","
                + "\"tokenType\":\"Bearer\",\"expiresInSeconds\":900}"));
        // Retry với token mới: thành công.
        server.enqueue(ok("{\"id\":12}"));

        User user = client.execute(callMe());

        assertEquals(12L, user.getId());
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
            server.enqueue(unauthorized("hết hạn"));
        }
        server.enqueue(ok("{\"accessToken\":\"new\",\"refreshToken\":\"refresh-2\","
                + "\"expiresInSeconds\":900}"));
        // Ba request gọi lại sau khi có token mới đều cần response.
        for (int i = 0; i < 3; i++) {
            server.enqueue(ok("{\"id\":12}"));
        }

        final List<Throwable> failures = Collections.synchronizedList(new ArrayList<>());
        Thread[] threads = new Thread[3];
        for (int i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> {
                try {
                    client.execute(callMe());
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

        // Server chỉ nhận đúng một request /auth/refresh. Retry sau đó 401 lại
        // (vì không còn response trong hàng đợi) nên có thể có thêm request,
        // nhưng quan trọng là refresh không được gọi quá một lần.
        int refreshCalls = 0;
        RecordedRequest request;
        while ((request = server.takeRequest(1, TimeUnit.SECONDS)) != null) {
            if ("/api/v1/auth/refresh".equals(request.getPath())) {
                refreshCalls++;
            }
        }
        assertEquals("Refresh phải là single-flight", 1, refreshCalls);
        assertEquals("new", tokenStore.accessToken);
        assertTrue("Khong duoc co loi mang", failures.isEmpty());
    }

    @Test
    public void failedRefreshClearsSessionAndReportsUnauthorized() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(unauthorized("access hết hạn"));
        server.enqueue(unauthorized("Refresh Token không hợp lệ hoặc đã hết hạn"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertTrue("Phiên phải bị xoá khi server từ chối refresh token", tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    @Test
    public void lockedAccountOnRefreshShowsLockNotPlainExpiry() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";
        String[] locked = {null};
        int[] expired = {0};
        ApiClient.setAccountLockedListener(m -> locked[0] = m);
        ApiClient.setSessionExpiredListener(() -> expired[0]++);

        server.enqueue(unauthorized("access hết hạn"));
        server.enqueue(new MockResponse().setResponseCode(403)
                .setBody("{\"success\":false,\"message\":\"Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.\"}"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        } finally {
            ApiClient.setAccountLockedListener(null);
        }

        assertEquals("Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.", locked[0]);
        assertEquals("Khóa thì không báo hết phiên", 0, expired[0]);
        assertTrue(tokenStore.cleared);
    }

    @Test
    public void deadSessionNotifiesListenerOnce() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";
        int[] calls = {0};
        ApiClient.setSessionExpiredListener(() -> calls[0]++);

        server.enqueue(unauthorized("access hết hạn"));
        server.enqueue(unauthorized("Refresh Token không hợp lệ"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException ignored) {
            // mong đợi
        }

        assertEquals("Phiên chết phải báo UI để về màn đăng nhập", 1, calls[0]);
    }

    @Test
    public void transientFailureDoesNotNotifyListener() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";
        int[] calls = {0};
        ApiClient.setSessionExpiredListener(() -> calls[0]++);

        server.enqueue(unauthorized("access hết hạn"));
        server.enqueue(new MockResponse().setResponseCode(503)
                .setBody("{\"success\":false,\"message\":\"Service Unavailable\"}"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException ignored) {
            // mong đợi
        }

        assertEquals("Mất mạng không được đăng xuất người dùng", 0, calls[0]);
    }

    /**
     * Mất mạng khi refresh không có nghĩa là phiên đã chết: xoá token lúc này
     * sẽ đăng xuất người dùng oan chỉ vì wifi chập chờn.
     */
    @Test
    public void transientRefreshFailureDoesNotClearSession() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(unauthorized("access hết hạn"));
        // /auth/refresh trả 503: lỗi phía server, còn thử lại được.
        server.enqueue(new MockResponse().setResponseCode(503)
                .setBody("{\"success\":false,\"message\":\"Service Unavailable\"}"));

        try {
            client.execute(callMe());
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
    public void refreshSucceededButRetryStillUnauthorizedClearsSession() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(unauthorized("hết hạn"));
        server.enqueue(ok("{\"accessToken\":\"new\",\"refreshToken\":\"refresh-2\","
                + "\"expiresInSeconds\":900}"));
        // Token mới cũng bị từ chối: phiên đã bị thu hồi ở server.
        server.enqueue(unauthorized("Access Token không hợp lệ"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertTrue("Token mới cũng bị từ chối thì phiên thật sự đã chết", tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    @Test
    public void unauthorizedWithoutRefreshTokenDoesNotCallRefresh() {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = null;

        server.enqueue(unauthorized("hết hạn"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertEquals("Không được gọi refresh khi không có refresh token",
                1, server.getRequestCount());
    }

    @Test
    public void publicEndpointWith401DoesNotTriggerRefresh() {
        // Sai mật khẩu: 401 nhưng không phải token hết hạn.
        tokenStore.accessToken = null;
        tokenStore.refreshToken = "refresh-1";

        server.enqueue(unauthorized("Số điện thoại hoặc mật khẩu không chính xác"));

        try {
            client.execute(call("auth/login", false, true,
                    () -> client.rawApi().login(LoginBody.byPhone("0901234567", "sai"))));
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

        server.enqueue(unauthorized("Chưa được xác thực"));

        try {
            client.execute(callMe());
            fail();
        } catch (ApiException ignored) {
            // mong đợi
        }

        assertNull(server.takeRequest().getHeader("Authorization"));
    }

    // ------------------------------------------------------------------ base url

    @Test
    public void baseUrlWithoutTrailingSlashStillProducesSingleSlash() throws Exception {
        server.enqueue(ok("{\"status\":\"UP\"}"));

        client.execute(call("health", false, true, client.rawApi()::health));

        assertEquals("/api/v1/health", server.takeRequest().getPath());
    }

    // ---------------------------------------------------------------- helper

    @NonNull
    private ApiCall<User> callMe() {
        return call("GET auth/me", true, true, client.rawApi()::me);
    }

    @NonNull
    private static <T> ApiCall<T> call(
            @NonNull String description,
            boolean requiresAuth,
            boolean expectsData,
            @NonNull ApiCall.Factory<T> factory
    ) {
        return new ApiCall<>(factory, description, requiresAuth, expectsData);
    }

    @NonNull
    private static MockResponse ok(@NonNull String dataJson) {
        return new MockResponse().setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":" + dataJson + "}");
    }

    @NonNull
    private static MockResponse unauthorized(@NonNull String message) {
        return new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}");
    }

    // --------------------------------------------------------------- test double

    /** Token store in-memory, thay cho SharedPreferences trên JVM. */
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
