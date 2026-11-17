package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.body.RefreshTokenBody;
import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.data.model.AuthSession;

import com.google.gson.stream.MalformedJsonException;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Diem duy nhat di ra backend, dung Retrofit + Gson lam tang HTTP.
 *
 * <p>Nhiem vu:
 * <ol>
 *   <li>Gan {@code Authorization: Bearer <accessToken>} cho endpoint can token
 *       (xem {@link #isPublicPath}).</li>
 *   <li>Boc envelope {@code {success, message, data}} va tra ve model.</li>
 *   <li>Khi gap 401 o endpoint can token: refresh **mot lan** roi goi lai. Nhieu
 *       request cung 401 chi refresh mot lan (single-flight).</li>
 *   <li>Chuan hoa moi loi thanh {@link ApiException}.</li>
 * </ol>
 *
 * <p>Vi sao khong dat timeout ngan hon: backend that o VPS cach xa, nhung 15s
 * connect / 30s read du cho ca truong hop mang 3G cham. Dat ngan hon lam
 * nguoi dung nhin thay loi mang trong khi server van dang xu ly.
 */
public final class ApiClient {

    private static volatile ApiClient instance;

    private static volatile Runnable sessionExpiredListener;

    /**
     * Endpoint khong can token. Danh sach nay phai khop voi {@code permitAll}
     * cua {@code SecurityConfig} ben backend.
     */
    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
            "auth/register",
            "auth/totp/setup",
            "auth/totp/confirm",
            "auth/login",
            "auth/refresh",
            "auth/logout",
            "auth/password/forgot",
            "auth/password/reset",
            "auth/oauth/google",
            "auth/oauth/google/phone",
            "auth/oauth/google/phone/resume",
            "auth/oauth/google/phone/confirm",
            "auth/passkeys/login/options",
            "auth/passkeys/login/finish",
            "health"
    ));

    private final HttpUrl baseUrl;
    private final TokenStore tokenStore;
    private final OkHttpClient httpClient;
    private final Retrofit retrofit;
    private final StudyYApi api;
    private final ApiService service;

    private final Object refreshLock = new Object();

    private ApiClient(
            @NonNull HttpUrl baseUrl,
            @NonNull TokenStore tokenStore,
            @NonNull OkHttpClient httpClient
    ) {
        this.baseUrl = baseUrl;
        this.tokenStore = tokenStore;
        this.httpClient = httpClient;

        this.retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(GsonFactory.get()))
                .build();

        this.api = retrofit.create(StudyYApi.class);
        this.service = new ApiService(this, api);
    }

    // ------------------------------------------------------------- khoi tao

    @NonNull
    static ApiClient create(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore) {
        return new ApiClient(normalize(baseUrl), tokenStore, buildHttpClient(tokenStore));
    }

    /**
     * Nhu {@link #create(HttpUrl, TokenStore)} nhung dung
     * {@link OkHttpClient} rieng — de test gia lap timeout ngan thay vi cho
     * 30 giay.
     */
    @NonNull
    static ApiClient create(
            @NonNull HttpUrl baseUrl,
            @NonNull TokenStore tokenStore,
            @NonNull OkHttpClient httpClient
    ) {
        return new ApiClient(normalize(baseUrl), tokenStore, httpClient);
    }

    /**
     * Bo dau '/' o cuoi path nhung **giu lai** de Retrofit coi base URL la
     * thu muc. Retrofit bat buoc base URL ket thuc bang '/', neu khong no nem
     * {@code IllegalArgumentException} ngay khi tao.
     */
    @NonNull
    private static HttpUrl normalize(@NonNull HttpUrl url) {
        String text = url.toString();
        if (!text.endsWith("/")) {
            HttpUrl withSlash = HttpUrl.parse(text + "/");
            if (withSlash != null) {
                return withSlash;
            }
        }
        return url;
    }

    @NonNull
    public static ApiClient get() {
        ApiClient current = instance;
        if (current == null) {
            throw new IllegalStateException(
                    "ApiClient chưa được khởi tạo. Gọi ApiClient.install(...) trong Application.onCreate()."
            );
        }
        return current;
    }

    @NonNull
    public static ApiClient install(@NonNull TokenStore tokenStore) {
        ApiClient created = new ApiClient(
                resolveBaseUrl(Constants.BASE_URL),
                tokenStore,
                buildHttpClient(tokenStore)
        );
        instance = created;
        return created;
    }

    /** Dung cho test: thay client hien tai bang mot client tro ve MockWebServer. */
    static void setInstanceForTest(@Nullable ApiClient client) {
        instance = client;
    }

    /**
     * Dung cho unit test o package khac: cai mot client tro ve
     * {@link okhttp3.mockwebserver.MockWebServer} ma khong can
     * {@code android.content.Context}.
     */
    @NonNull
    public static ApiClient installForTest(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore) {
        ApiClient created = create(baseUrl, tokenStore);
        instance = created;
        return created;
    }

    /** Xoa client dung chung sau khi test xong. */
    public static void clearForTest() {
        instance = null;
    }

    @NonNull
    private static OkHttpClient buildHttpClient(@NonNull TokenStore tokenStore) {
        return new OkHttpClient.Builder()
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(Constants.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .callTimeout(Constants.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(new JsonHeadersInterceptor())
                .addInterceptor(new AuthInterceptor(tokenStore))
                .build();
    }

    @NonNull
    private static HttpUrl resolveBaseUrl(@NonNull String raw) {
        String trimmed = raw.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        HttpUrl parsed = HttpUrl.parse(trimmed + "/");
        if (parsed == null) {
            throw new IllegalArgumentException("API_BASE_URL không hợp lệ: " + raw);
        }
        return parsed;
    }

    @NonNull
    public HttpUrl getBaseUrl() {
        return baseUrl;
    }

    /** Retrofit service tho — chi dung trong tang network va test. */
    @NonNull
    StudyYApi rawApi() {
        return api;
    }

    /** Facade tra ve {@link ApiCall}: day la cai ma repository su dung. */
    @NonNull
    public ApiService api() {
        return service;
    }

    // ------------------------------------------------------------- interceptors

    /** Header chung cho moi request. */
    private static final class JsonHeadersInterceptor implements Interceptor {
        @NonNull
        @Override
        public okhttp3.Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request().newBuilder()
                    .header(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON)
                    // Backend/Cloudflare tu choi request khong co User-Agent ro rang.
                    .header("Accept", "application/json")
                    .header("User-Agent", "StudyY-Android")
                    .build();
            return chain.proceed(request);
        }
    }

    /**
     * Gan Bearer token cho endpoint can token.
     *
     * <p>Doc token tai thoi diem gui, khong phai luc tao call: sau khi refresh
     * xong, {@link ApiCall#newCall()} tao call moi va header tu lay token moi.
     */
    private static final class AuthInterceptor implements Interceptor {

        private final TokenStore tokenStore;

        AuthInterceptor(@NonNull TokenStore tokenStore) {
            this.tokenStore = tokenStore;
        }

        @NonNull
        @Override
        public okhttp3.Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request();

            if (isPublicPath(relativePath(request.url()))) {
                return chain.proceed(request);
            }

            String token = tokenStore.getAccessToken();
            if (token == null || token.isEmpty()) {
                return chain.proceed(request);
            }

            Request authorized = request.newBuilder()
                    .header(
                            Constants.HEADER_AUTHORIZATION,
                            Constants.BEARER_PREFIX + token
                    )
                    .build();
            return chain.proceed(authorized);
        }
    }

    /** Path tuong doi so voi base URL, vi du {@code auth/login}. */
    @NonNull
    private static String relativePath(@NonNull HttpUrl url) {
        List<String> segments = url.pathSegments();
        int size = segments.size();
        // '/api/v1/auth/login' -> segments [api, v1, auth, login]
        int start = 0;
        while (start < size && "api".equals(segments.get(start))) {
            start++;
        }
        if (start < size && segments.get(start).matches("v\\d+")) {
            start++;
        }
        StringBuilder builder = new StringBuilder();
        for (int i = start; i < size; i++) {
            if (builder.length() > 0) {
                builder.append('/');
            }
            builder.append(segments.get(i));
        }
        return builder.toString();
    }

    private static boolean isPublicPath(@NonNull String path) {
        return PUBLIC_PATHS.contains(path);
    }

    // ------------------------------------------------------------------ execute

    /**
     * Chay mot {@link ApiCall} blocking. Goi tu luong nen.
     *
     * @throws ApiException moi loi da duoc chuan hoa
     */
    @Nullable
    <T> T execute(@NonNull ApiCall<T> apiCall) throws ApiException {
        // Token da dung cho request nay: can biet de phan biet "minh vua
        // refresh" voi "luong khac da refresh xong trong luc minh cho khoa".
        String tokenUsed = apiCall.isAuthenticated() ? tokenStore.getAccessToken() : null;

        Response<ApiResponse<T>> response = send(apiCall.newCall(), apiCall);

        if (response.code() == 401 && apiCall.isAuthenticated()) {
            int status = response.code();
            String backendMessage = messageOf(response);
            closeQuietly(response);

            // refreshAccessToken nem ApiException khi loi la tam thoi (mat mang,
            // timeout): luc do KHONG duoc xoa phien, neu khong nguoi dung se bi
            // dang xuat oan chi vi wifi chap chon.
            String refreshed = refreshAccessToken(tokenUsed);
            if (refreshed == null) {
                expireSession();
                throw new ApiException(
                        ApiException.Kind.UNAUTHORIZED,
                        status,
                        backendMessage != null
                                ? backendMessage
                                : "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                );
            }

            // Goi lai dung mot lan voi token moi.
            response = send(apiCall.newCall(), apiCall);
            if (response.code() == 401) {
                String retryMessage = messageOf(response);
                closeQuietly(response);
                expireSession();
                throw new ApiException(
                        ApiException.Kind.UNAUTHORIZED,
                        401,
                        retryMessage != null
                                ? retryMessage
                                : "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                );
            }
        }

        return unwrap(apiCall, response);
    }

    /**
     * Phien da chet o server: xoa token roi bao UI de dua nguoi dung ve man
     * dang nhap. Chay tren luong nen; listener tu chuyen ve main thread.
     */
    private void expireSession() {
        tokenStore.clear();
        Runnable listener = sessionExpiredListener;
        if (listener != null) {
            listener.run();
        }
    }

    /** Dat boi MainActivity; null khi Activity bi huy de khong giu tham chieu. */
    public static void setSessionExpiredListener(@Nullable Runnable listener) {
        sessionExpiredListener = listener;
    }

    /** Gui mot lan, gan call vao ApiCall de {@link ApiCall#cancel()} huy duoc. */
    @NonNull
    private <T> Response<ApiResponse<T>> send(
            @NonNull Call<ApiResponse<T>> call,
            @NonNull ApiCall<T> apiCall
    ) throws ApiException {
        apiCall.attach(call);
        try {
            return call.execute();
        } catch (RuntimeException e) {
            // Gson nem JsonSyntaxException / JsonIOException / IllegalStateException
            // khi body khong dung kieu. Retrofit khong boc cac loi nay thanh
            // IOException, nen phai bat rieng, neu khong no se thoat ra UI duoi
            // dang RuntimeException va lam chet app.
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    0,
                    "Dữ liệu trả về không đúng định dạng mong đợi.",
                    e
            );
        } catch (IOException e) {
            if (e instanceof MalformedJsonException) {
                // Body cat giua chung: loi dinh dang, khong phai loi mang.
                throw new ApiException(
                        ApiException.Kind.PARSE,
                        0,
                        "Máy chủ trả về dữ liệu không đúng định dạng.",
                        e
                );
            }
            if (isTimeout(e)) {
                throw new ApiException(
                        ApiException.Kind.TIMEOUT,
                        0,
                        "Máy chủ phản hồi quá lâu. Vui lòng kiểm tra kết nối và thử lại.",
                        e
                );
            }
            if (call.isCanceled()) {
                throw new ApiException(
                        ApiException.Kind.NETWORK,
                        0,
                        "Yêu cầu đã bị huỷ.",
                        e
                );
            }
            throw new ApiException(
                    ApiException.Kind.NETWORK,
                    0,
                    "Không kết nối được máy chủ. Vui lòng kiểm tra mạng và thử lại.",
                    e
            );
        } finally {
            apiCall.detach();
        }
    }

    /** True neu IOException thuc chat la het thoi gian cho. */
    private static boolean isTimeout(@NonNull IOException e) {
        if (e instanceof SocketTimeoutException || e instanceof InterruptedIOException) {
            return true;
        }
        String message = e.getMessage();
        return message != null && message.toLowerCase(Locale.ROOT).contains("timeout");
    }

    private static void closeQuietly(@NonNull Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body != null) {
            body.close();
        }
    }

    /**
     * Boc envelope va map sang model.
     *
     * <p>HTTP status va {@code success} la hai thu doc lap: backend co the tra
     * 200 kem {@code success=false}, va loi 4xx cung co envelope day du de lay
     * {@code message} hien thi.
     */
    @Nullable
    private <T> T unwrap(
            @NonNull ApiCall<T> apiCall,
            @NonNull Response<ApiResponse<T>> response
    ) throws ApiException {

        int status = response.code();
        boolean httpOk = response.isSuccessful();

        // Kiem tra status truoc khi doc body: 4xx/5xx co the kem body khong
        // phai JSON (proxy, trang loi HTML) va van phai bao dung nhom loi theo
        // status, khong phai PARSE.
        if (!httpOk) {
            String message = messageOf(response);
            closeQuietly(response);
            throw new ApiException(
                    ApiException.kindForStatus(status),
                    status,
                    message
            );
        }

        ApiResponse<T> envelope = response.body();
        ResponseBody errorBody = response.errorBody();
        if (errorBody != null) {
            errorBody.close();
        }

        // 204 No Content: Retrofit tra body null. Chap nhan duoc voi endpoint
        // khong tra du lieu (vi du study /active khi khong co phien).
        if (envelope == null) {
            if (status == 204 || !apiCall.expectsData()) {
                return null;
            }
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    status,
                    "Máy chủ không trả về dữ liệu."
            );
        }

        String message = envelope.getMessage();
        if (message != null && message.trim().isEmpty()) {
            message = null;
        }

        if (!envelope.isSuccess()) {
            throw new ApiException(
                    // 2xx + success=false la loi nghiep vu, khong phai UNKNOWN.
                    ApiException.Kind.VALIDATION,
                    status,
                    message
            );
        }

        T data = envelope.getData();
        if (data == null) {
            if (!apiCall.expectsData()) {
                return null;
            }
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    status,
                    message != null ? message : "Máy chủ không trả về dữ liệu mong đợi."
            );
        }

        return data;
    }

    /** Doc {@code message} trong error body; null neu body rong hoac khong phai JSON envelope. */
    @Nullable
    private static String messageOf(@NonNull Response<?> response) {
        ResponseBody body = response.errorBody();
        if (body == null) {
            return null;
        }
        try {
            String raw = body.string();
            if (raw == null || raw.trim().isEmpty()) {
                return null;
            }
            ApiResponse<?> parsed = GsonFactory.get().fromJson(raw, ApiResponse.class);
            if (parsed == null || parsed.getMessage() == null) {
                return null;
            }
            String message = parsed.getMessage().trim();
            return message.isEmpty() ? null : message;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ refresh

    /**
     * Lay access token moi.
     *
     * <p>Single-flight: neu hai request cung nhan 401, request vao khoa truoc se
     * refresh, request sau thay token da doi thi dung luon token moi — tranh
     * tinh trang refresh token bi rotate hai lan va ca hai cung hong.
     *
     * @return access token moi, hoac null neu **server tu choi** refresh token
     * @throws ApiException khi loi la tam thoi (mat mang, timeout) — caller
     *                      khong duoc xoa phien trong truong hop nay
     */
    @Nullable
    private String refreshAccessToken(@Nullable String staleAccess) throws ApiException {
        synchronized (refreshLock) {
            String currentAccess = tokenStore.getAccessToken();
            if (currentAccess != null && !currentAccess.equals(staleAccess)) {
                // Luong khac da refresh xong trong luc ta cho khoa.
                return currentAccess;
            }

            String refreshToken = tokenStore.getRefreshToken();
            if (refreshToken == null || refreshToken.isEmpty()) {
                return null;
            }

            RefreshOutcome outcome = requestRefresh(refreshToken);
            if (outcome.session == null || outcome.session.getAccessToken().isEmpty()) {
                if (outcome.transientFailure) {
                    throw new ApiException(
                            ApiException.Kind.NETWORK,
                            0,
                            "Không kết nối được máy chủ. Vui lòng kiểm tra mạng và thử lại."
                    );
                }
                return null;
            }

            tokenStore.saveSession(outcome.session);
            return outcome.session.getAccessToken();
        }
    }

    /**
     * Goi {@code POST /auth/refresh} bang mot call rieng, khong qua
     * {@link ApiCall} de tranh de quy vo han khi refresh cung tra 401.
     *
     * <p>Duong dan nay nam trong {@link #PUBLIC_PATHS} nen
     * {@link AuthInterceptor} khong gan Bearer — refresh token di trong body.
     */
    @NonNull
    private RefreshOutcome requestRefresh(@NonNull String refreshToken) {
        Call<ApiResponse<AuthSession>> call =
                api.refresh(new RefreshTokenBody(refreshToken));

        try {
            Response<ApiResponse<AuthSession>> response = call.execute();

            if (!response.isSuccessful()) {
                closeQuietly(response);
                // 401/403: server tu choi. 5xx: loi phia server, con thu lai duoc.
                return response.code() >= 500
                        ? RefreshOutcome.transientFailure()
                        : RefreshOutcome.rejected();
            }

            ApiResponse<AuthSession> envelope = response.body();
            ResponseBody errorBody = response.errorBody();
            if (errorBody != null) {
                errorBody.close();
            }
            if (envelope == null || !envelope.isSuccess() || envelope.getData() == null) {
                return RefreshOutcome.rejected();
            }
            return RefreshOutcome.success(envelope.getData());
        } catch (IOException e) {
            // Mat mang / timeout: khong ket luan duoc la phien da chet.
            return RefreshOutcome.transientFailure();
        }
    }

    /** Ket qua cua mot lan goi {@code /auth/refresh}. */
    private static final class RefreshOutcome {
        @Nullable final AuthSession session;
        /** True khi loi tam thoi (mang/server 5xx) — KHONG duoc xoa phien. */
        final boolean transientFailure;

        private RefreshOutcome(@Nullable AuthSession session, boolean transientFailure) {
            this.session = session;
            this.transientFailure = transientFailure;
        }

        @NonNull
        static RefreshOutcome success(@NonNull AuthSession session) {
            return new RefreshOutcome(session, false);
        }

        @NonNull
        static RefreshOutcome rejected() {
            return new RefreshOutcome(null, false);
        }

        @NonNull
        static RefreshOutcome transientFailure() {
            return new RefreshOutcome(null, true);
        }
    }
}
