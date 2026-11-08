package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Kiem tra {@link ApiService} gui dung method, duong dan va body cho tung
 * endpoint — hop dong duoc mo ta trong {@code docs/API.md}.
 *
 * <p>Test nay bat loi go sai ten field JSON hoac sai duong dan, nhung thu ma
 * trinh bien dich khong the phat hien.
 */
public class ApiServiceTest {

    private MockWebServer server;
    private ApiClient client;
    private ApiService api;
    private ApiClientTest.FakeTokenStore tokenStore;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        tokenStore = new ApiClientTest.FakeTokenStore();
        tokenStore.accessToken = "test-access-token";
        client = ApiClient.create(server.url("/api/v1/"), tokenStore);
        ApiClient.setInstanceForTest(client);
        api = ApiService.get();
    }

    @After
    public void tearDown() throws Exception {
        ApiClient.setInstanceForTest(null);
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // xem ApiClientTest.tearDown
        }
    }

    // ------------------------------------------------------------- dang ky

    @Test
    public void registerPostsFullPayload() throws Exception {
        enqueueOk("{\"userId\":12,\"phoneNumber\":\"0901234567\","
                + "\"phoneVerified\":false,\"verificationRequired\":true,"
                + "\"totp\":{\"secret\":\"ABC\",\"otpauthUri\":\"otpauth://x\"}}");

        api.register("Nguyễn", "An", "0901234567", "MatKhau123", "MatKhau123", true).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/auth/register", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("Nguyễn", body.getString("lastName"));
        assertEquals("An", body.getString("firstName"));
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("MatKhau123", body.getString("password"));
        assertEquals("MatKhau123", body.getString("confirmPassword"));
        assertTrue(body.getBoolean("acceptedTerms"));
        assertNull("Đăng ký không cần token", request.getHeader("Authorization"));
    }

    @Test
    public void confirmTotpPostsPhoneAndCode() throws Exception {
        enqueueOk("{\"totpEnabled\":true,\"phoneVerified\":true,\"recoveryCodes\":[\"A\"]}");

        api.confirmTotp("0901234567", "123456").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/totp/confirm", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("123456", body.getString("code"));
    }

    @Test
    public void setupTotpPostsPhoneAndPassword() throws Exception {
        enqueueOk("{\"secret\":\"ABC\",\"otpauthUri\":\"otpauth://x\"}");

        api.setupTotp("0901234567", "MatKhau123").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/totp/setup", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("MatKhau123", body.getString("password"));
    }

    // ------------------------------------------------------------ dang nhap

    @Test
    public void loginPostsCredentialsWithoutToken() throws Exception {
        enqueueOk("{\"accessToken\":\"a\",\"refreshToken\":\"r\",\"expiresInSeconds\":900}");

        api.login("0901234567", "MatKhau123").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/auth/login", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("MatKhau123", body.getString("password"));
        assertNull(request.getHeader("Authorization"));
    }

    @Test
    public void refreshPostsRefreshToken() throws Exception {
        enqueueOk("{\"accessToken\":\"a2\",\"refreshToken\":\"r2\",\"expiresInSeconds\":900}");

        api.refresh("r1").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/refresh", request.getPath());
        assertEquals("r1", new JSONObject(request.getBody().readUtf8()).getString("refreshToken"));
    }

    @Test
    public void logoutIsPublicAndIdentifiedByRefreshToken() throws Exception {
        enqueueOkNullData();
        client.execute(ApiService.get().logout("r1"));

        RecordedRequest request = server.takeRequest();
        assertEquals("POST", request.getMethod());
        assertEquals("/api/v1/auth/logout", request.getPath());
        assertNull("Backend không yêu cầu Bearer cho /auth/logout",
                request.getHeader("Authorization"));
        assertEquals("r1", new JSONObject(request.getBody().readUtf8()).getString("refreshToken"));
    }

    @Test
    public void logoutWorksEvenWhenAccessTokenExpired() throws Exception {
        // Access token rỗng: nếu logout đánh dấu authenticated thì ApiClient sẽ
        // gọi refresh trước, và mất mạng là không đăng xuất được.
        tokenStore.accessToken = null;
        tokenStore.refreshToken = "refresh-1";
        enqueueOkNullData();

        client.execute(ApiService.get().logout("refresh-1"));

        // Chỉ có đúng một request: không có lần gọi /auth/refresh nào.
        assertEquals(1, server.getRequestCount());
        assertEquals("/api/v1/auth/logout", server.takeRequest().getPath());
    }

    @Test
    public void meUsesGetWithPath() throws Exception {
        enqueueOk("{\"id\":12,\"hasPassword\":true}");

        api.me().execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/auth/me", request.getPath());
    }

    // -------------------------------------------------------------- mat khau

    @Test
    public void forgotPasswordSendsOnlyPhoneNumber() throws Exception {
        enqueueOk("{\"success\":true,\"message\":\"neu tai khoan hop le\",\"data\":null}");

        api.forgotPassword("0901234567").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/password/forgot", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals(1, body.length());
    }

    @Test
    public void resetPasswordAcceptsRecoveryCode() throws Exception {
        enqueueOk("{\"success\":true,\"data\":null}");

        api.resetPassword("0901234567", "7QF4G-TU26X", "MatKhauMoi456", "MatKhauMoi456").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/password/reset", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("7QF4G-TU26X", body.getString("code"));
        assertEquals("MatKhauMoi456", body.getString("newPassword"));
        assertEquals("MatKhauMoi456", body.getString("confirmPassword"));
    }

    @Test
    public void changePasswordOmitsCurrentPasswordWhenFirstTime() throws Exception {
        enqueueOk("{\"success\":true,\"data\":null}");

        api.changePassword("MatKhauMoi456", "MatKhauMoi456", null).execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/password/change", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertFalse("Tài khoản Google chưa có mật khẩu thì bỏ hẳn currentPassword",
                body.has("currentPassword"));
        assertEquals("MatKhauMoi456", body.getString("newPassword"));
    }

    @Test
    public void changePasswordIncludesCurrentPasswordWhenProvided() throws Exception {
        enqueueOk("{\"success\":true,\"data\":null}");

        api.changePassword("Moi45678", "Moi45678", "Cu123456").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertEquals("Cu123456", body.getString("currentPassword"));
    }

    // --------------------------------------------------------------- google

    @Test
    public void googleLoginPostsIdToken() throws Exception {
        enqueueOk("{\"onboardingRequired\":false,\"nextStep\":\"DONE\",\"session\":null}");

        api.loginWithGoogle("google-id-token").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google", request.getPath());
        assertEquals("google-id-token",
                new JSONObject(request.getBody().readUtf8()).getString("idToken"));
    }

    @Test
    public void googlePhoneLinkPostsLinkTokenAndName() throws Exception {
        enqueueOk("{\"userId\":21,\"phoneNumber\":\"0901234567\",\"totp\":{\"secret\":\"S\"}}");

        api.linkGooglePhone("link-abc", "0901234567", "Nguyễn", "An").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google/phone", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("link-abc", body.getString("linkToken"));
        assertEquals("0901234567", body.getString("phoneNumber"));
        assertEquals("Nguyễn", body.getString("lastName"));
        assertEquals("An", body.getString("firstName"));
    }

    @Test
    public void googlePhoneLinkOmitsEmptyNameFields() throws Exception {
        enqueueOk("{\"userId\":21,\"phoneNumber\":\"0901234567\",\"totp\":{\"secret\":\"S\"}}");

        api.linkGooglePhone("link-abc", "0901234567", null, "").execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertFalse(body.has("lastName"));
        assertFalse(body.has("firstName"));
    }

    @Test
    public void googlePhoneResumeSendsOnlyLinkToken() throws Exception {
        enqueueOk("{\"userId\":21,\"totp\":{\"secret\":\"S\"}}");

        api.resumeGooglePhoneLink("link-abc").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google/phone/resume", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("link-abc", body.getString("linkToken"));
        assertEquals(1, body.length());
    }

    @Test
    public void googlePhoneConfirmSendsLinkTokenAndCode() throws Exception {
        enqueueOk("{\"session\":{\"accessToken\":\"a\",\"refreshToken\":\"r\"},"
                + "\"totpEnabled\":true,\"recoveryCodes\":[\"A\"]}");

        api.confirmGooglePhoneLink("link-abc", "123456").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/oauth/google/phone/confirm", request.getPath());
        JSONObject body = new JSONObject(request.getBody().readUtf8());
        assertEquals("link-abc", body.getString("linkToken"));
        assertEquals("123456", body.getString("code"));
    }

    // ------------------------------------------------------------- tai khoan

    @Test
    public void deleteAccountUsesDeleteWithPassword() throws Exception {
        enqueueOk("{\"success\":true,\"message\":\"Tài khoản đã được xóa\",\"data\":null}");

        api.deleteAccount("MatKhau123").execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("DELETE", request.getMethod());
        assertEquals("/api/v1/users/me", request.getPath());
        assertEquals("MatKhau123",
                new JSONObject(request.getBody().readUtf8()).getString("password"));
    }

    @Test
    public void deleteAccountSendsEmptyPasswordForGoogleAccounts() throws Exception {
        enqueueOk("{\"success\":true,\"data\":null}");

        api.deleteAccount(null).execute();

        JSONObject body = new JSONObject(server.takeRequest().getBody().readUtf8());
        assertTrue(body.has("password"));
        assertEquals("", body.getString("password"));
    }

    @Test
    public void healthIsPublicGet() throws Exception {
        enqueueOk("{\"status\":\"UP\",\"time\":\"2026-11-08T01:23:45Z\"}");

        JSONObject data = api.health().execute();

        assertEquals("UP", data.getString("status"));
        RecordedRequest request = server.takeRequest();
        assertEquals("GET", request.getMethod());
        assertEquals("/api/v1/health", request.getPath());
        assertNull(request.getHeader("Authorization"));
    }

    // ---------------------------------------------------------------- helper

    private void enqueueOk(String dataJson) {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":" + dataJson + "}"));
    }

    /** Response thành công với {@code data = null} (endpoint không trả dữ liệu). */
    private void enqueueOkNullData() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":null}"));
    }

    /** Duong dan phai duoc ghep dung khi base co '/' cuoi (nhu BuildConfig). */
    @Test
    public void trailingSlashInBaseUrlDoesNotDoubleSlash() throws Exception {
        enqueueOk("{\"status\":\"UP\"}");
        api.health().execute();
        assertEquals("/api/v1/health", server.takeRequest().getPath());
    }
}
