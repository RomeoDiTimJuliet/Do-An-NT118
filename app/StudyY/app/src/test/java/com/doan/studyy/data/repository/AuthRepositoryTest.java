package com.doan.studyy.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.ApiService;
import com.doan.studyy.core.network.TokenStore;
import com.doan.studyy.data.model.AuthSession;
import com.doan.studyy.data.model.GoogleLoginResult;
import com.doan.studyy.data.model.User;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

import okhttp3.HttpUrl;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

/**
 * Kiem tra {@link AuthRepository} â€” noi duy nhat quyet dinh khi nao luu va xoa
 * phien dang nhap.
 */
public class AuthRepositoryTest {

    private MockWebServer server;
    private TokenStoreStub tokenStore;
    private AuthRepository repository;

    @Before
    public void setUp() throws Exception {
        server = new MockWebServer();
        server.start();
        tokenStore = new TokenStoreStub();
        ApiClient.installForTest(server.url("/api/v1/"), tokenStore);
        repository = new AuthRepository(ApiService.get(), tokenStore);
    }

    @After
    public void tearDown() throws Exception {
        AuthRepository.setInstanceForTest(null);
        ApiClient.clearForTest();
        try {
            server.shutdown();
        } catch (IOException ignored) {
            // xem ApiClientTest.tearDown
        }
    }

    // ----------------------------------------------------------------- login

    @Test
    public void loginStoresBothTokens() throws Exception {
        server.enqueue(ok("\"accessToken\":\"access-1\",\"refreshToken\":\"refresh-1\","
                + "\"tokenType\":\"Bearer\",\"expiresInSeconds\":900"));

        AuthSession session = repository.login("0901234567", "MatKhau123").execute();

        assertEquals("access-1", session.getAccessToken());
        assertEquals("access-1", tokenStore.accessToken);
        assertEquals("refresh-1", tokenStore.refreshToken);
        assertFalse(tokenStore.cleared);
    }

    @Test
    public void failedLoginDoesNotStoreAnything() {
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"success\":false,\"message\":\"Sá»‘ Ä‘iá»‡n thoáº¡i hoáº·c máº­t kháº©u khÃ´ng chÃ­nh xÃ¡c\"}"));

        try {
            repository.login("0901234567", "sai").execute();
            fail();
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.UNAUTHORIZED, e.getKind());
        }

        assertNull(tokenStore.accessToken);
        assertNull(tokenStore.refreshToken);
    }

    // ---------------------------------------------------------------- logout

    @Test
    public void logoutRevokesOnServerAndClearsLocalSession() throws Exception {
        tokenStore.accessToken = "access-1";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(okNullData());

        repository.logout().execute();

        RecordedRequest request = server.takeRequest();
        assertEquals("/api/v1/auth/logout", request.getPath());
        assertTrue(request.getBody().readUtf8().contains("refresh-1"));

        assertNull(tokenStore.accessToken);
        assertNull(tokenStore.refreshToken);
        assertTrue(tokenStore.cleared);
    }

    @Test
    public void logoutWithoutServerSessionClearsLocallyWithoutRequest() throws Exception {
        tokenStore.accessToken = null;
        tokenStore.refreshToken = null;

        repository.logout().execute();

        assertEquals("KhÃ´ng Ä‘Æ°á»£c gá»i API khi chÆ°a cÃ³ refresh token", 0, server.getRequestCount());
        assertTrue(tokenStore.cleared);
    }

    /**
     * Nguoi dung bam "Dang xuat" thi phai thoat du server loi â€” neu khong
     * app se ket o trang thai da dang xuat nhung van con token.
     */
    @Test
    public void logoutClearsSessionEvenWhenServerFails() {
        tokenStore.accessToken = "access-1";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(new MockResponse().setResponseCode(500)
                .setBody("{\"success\":false,\"message\":\"lá»—i\"}"));

        try {
            repository.logout().execute();
        } catch (ApiException ignored) {
            // loi duoc bao cho UI, nhung phien van phai bi xoa
        }

        assertTrue(tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    // --------------------------------------------------------------- refresh

    @Test
    public void refreshOverwritesStoredTokens() throws Exception {
        tokenStore.accessToken = "old";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(ok("\"accessToken\":\"new\",\"refreshToken\":\"refresh-2\","
                + "\"expiresInSeconds\":900"));

        repository.refresh("refresh-1").execute();

        assertEquals("new", tokenStore.accessToken);
        assertEquals("refresh-2", tokenStore.refreshToken);
    }

    // ------------------------------------------------------------------- me

    @Test
    public void meMapsProfileIncludingGoogleAccountFlags() throws Exception {
        tokenStore.accessToken = "access-1";
        server.enqueue(ok("\"id\":21,\"phoneNumber\":null,\"email\":\"a@gmail.com\","
                + "\"firstName\":\"An\",\"lastName\":\"Nguyá»…n\","
                + "\"phoneVerified\":true,\"totpEnabled\":true,\"hasPassword\":false"));

        User user = repository.me().execute();

        assertEquals(21L, user.getId());
        assertNull(user.getPhoneNumber());
        assertEquals("a@gmail.com", user.getEmail());
        assertFalse("TÃ i khoáº£n Google chÆ°a Ä‘áº·t máº­t kháº©u", user.hasPassword());
        assertEquals("Nguyá»…n An", user.getDisplayName());
        assertEquals("NA", user.getInitials());
    }

    // ------------------------------------------------------------- mat khau

    @Test
    public void changePasswordClearsSessionBecauseServerRevokesAllTokens() throws Exception {
        tokenStore.accessToken = "access-1";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(okNullData());

        repository.changePassword("Moi45678", "Moi45678", "Cu123456").execute();

        assertTrue("Backend thu há»“i má»i phiÃªn nÃªn pháº£i xoÃ¡ token cá»¥c bá»™", tokenStore.cleared);
        assertNull(tokenStore.accessToken);
    }

    @Test
    public void deleteAccountClearsSession() throws Exception {
        tokenStore.accessToken = "access-1";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(okNullData());

        repository.deleteAccount("MatKhau123").execute();

        assertTrue(tokenStore.cleared);
    }

    @Test
    public void resetPasswordDoesNotTouchSession() throws Exception {
        tokenStore.accessToken = "access-1";
        tokenStore.refreshToken = "refresh-1";
        server.enqueue(okNullData());

        repository.resetPassword("0901234567", "123456", "Moi45678", "Moi45678").execute();

        assertFalse("Äáº·t láº¡i máº­t kháº©u á»Ÿ mÃ n hÃ¬nh chÆ°a Ä‘Äƒng nháº­p khÃ´ng Ä‘Æ°á»£c xoÃ¡ phiÃªn khÃ¡c",
                tokenStore.cleared);
    }

    // --------------------------------------------------------------- google

    @Test
    public void googleLoginStoresSessionWhenOnboardingIsDone() throws Exception {
        server.enqueue(ok("\"onboardingRequired\":false,\"nextStep\":\"DONE\","
                + "\"linkToken\":null,\"linkTokenExpiresInSeconds\":0,"
                + "\"account\":{\"userId\":12,\"email\":\"a@gmail.com\"},"
                + "\"session\":{\"accessToken\":\"g-access\",\"refreshToken\":\"g-refresh\","
                + "\"expiresInSeconds\":900}"));

        GoogleLoginResult result = repository.loginWithGoogle("id-token").execute();

        assertTrue(result.hasSession());
        assertEquals("g-access", tokenStore.accessToken);
        assertEquals("g-refresh", tokenStore.refreshToken);
    }

    @Test
    public void googleLoginDoesNotStoreSessionWhenOnboardingIsRequired() throws Exception {
        server.enqueue(ok("\"onboardingRequired\":true,\"nextStep\":\"PHONE\","
                + "\"linkToken\":\"link-abc\",\"linkTokenExpiresInSeconds\":900,"
                + "\"account\":{\"userId\":21,\"email\":\"a@gmail.com\"},"
                + "\"session\":null"));

        GoogleLoginResult result = repository.loginWithGoogle("id-token").execute();

        assertTrue(result.needsPhoneLink());
        assertEquals("link-abc", result.getLinkToken());
        assertNull("ChÆ°a xong onboarding thÃ¬ chÆ°a Ä‘Æ°á»£c coi lÃ  Ä‘Ã£ Ä‘Äƒng nháº­p", tokenStore.accessToken);
    }

    @Test
    public void googlePhoneConfirmStoresSession() throws Exception {
        server.enqueue(ok("\"session\":{\"accessToken\":\"g-access\","
                + "\"refreshToken\":\"g-refresh\",\"expiresInSeconds\":900},"
                + "\"totpEnabled\":true,\"phoneVerified\":true,\"recoveryCodes\":[\"A\",\"B\"]"));

        repository.confirmGooglePhoneLink("link-abc", "123456").execute();

        assertEquals("g-access", tokenStore.accessToken);
        assertEquals("g-refresh", tokenStore.refreshToken);
    }

    // -------------------------------------------------------------- trang thai

    @Test
    public void isLoggedInFollowsTokenStore() {
        assertFalse(repository.isLoggedIn());
        tokenStore.accessToken = "a";
        assertTrue(repository.isLoggedIn());
    }

    @Test
    public void clearSessionRemovesTokensWithoutCallingServer() {
        tokenStore.accessToken = "a";
        tokenStore.refreshToken = "r";

        repository.clearSession();

        assertTrue(tokenStore.cleared);
        assertNull(tokenStore.accessToken);
        assertEquals(0, server.getRequestCount());
    }

    // ---------------------------------------------------------------- helper

    private static MockResponse ok(String dataBody) {
        return new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":{" + dataBody + "}}");
    }

    /** Response thanh cong voi {@code data = null} (endpoint khong tra du lieu). */
    private static MockResponse okNullData() {
        return new MockResponse()
                .setResponseCode(200)
                .setBody("{\"success\":true,\"message\":\"ok\",\"data\":null}");
    }

    /** Token store in-memory cho JVM. */
    private static final class TokenStoreStub implements TokenStore {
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
