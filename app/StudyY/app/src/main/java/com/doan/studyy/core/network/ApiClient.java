package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.utils.Constants;
import com.doan.studyy.data.model.AuthSession;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 * Diem duy nhat di ra backend.
 *
 * <p>Nhiem vu:
 * <ol>
 *   <li>Dung request tu {@link ApiCall} (method, path, body, header).</li>
 *   <li>Gan {@code Authorization: Bearer <accessToken>} cho endpoint can token.</li>
 *   <li>Khi gap 401 o endpoint can token: refresh mot lan roi goi lai. Nhieu
 *       request cung 401 thi chi refresh **mot lan** (single-flight).</li>
 *   <li>Boc envelope {@code {success, message, data}} thanh model.</li>
 *   <li>Chuan hoa moi loi thanh {@link ApiException} co message tieng Viet.</li>
 * </ol>
 *
 * <p>Khong goi truc tiep: dung {@link ApiService} de lay {@link ApiCall}
 * roi de {@code BaseViewModel} chay tren luong nen.
 */
public final class ApiClient {

    private static final MediaType JSON_MEDIA_TYPE =
            MediaType.get(Constants.CONTENT_TYPE_JSON);

    private static volatile ApiClient instance;

    private final HttpUrl baseUrl;
    private final TokenStore tokenStore;
    private final OkHttpClient httpClient;

    /** Khoa cho phep chi mot luong refresh tai mot thoi diem. */
    private final Object refreshLock = new Object();

    /** Constructor that, dung {@link #get()} trong app. */
    private ApiClient(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore, @NonNull OkHttpClient httpClient) {
        this.baseUrl = baseUrl;
        this.tokenStore = tokenStore;
        this.httpClient = httpClient;
    }

    /**
     * Tao client cho test hoac cho mot base URL khac. Khong dung trong app —
     * app goi {@link #get()}.
     */
    @NonNull
    static ApiClient create(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore) {
        return new ApiClient(normalize(baseUrl), tokenStore, buildHttpClient());
    }

    /**
     * Nhu {@link #create(HttpUrl, TokenStore)} nhung dung {@link OkHttpClient}
     * rieng — de test gia lap timeout ngan thay vi cho 30 giay.
     */
    @NonNull
    static ApiClient create(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore, @NonNull OkHttpClient httpClient) {
        return new ApiClient(normalize(baseUrl), tokenStore, httpClient);
    }

    /** Bo path segment rong o cuoi de {@code addPathSegments()} khong sinh '//'. */
    @NonNull
    private static HttpUrl normalize(@NonNull HttpUrl url) {
        List<String> segments = url.pathSegments();
        int last = segments.size() - 1;
        if (last >= 0 && segments.get(last).isEmpty()) {
            HttpUrl.Builder builder = url.newBuilder();
            builder.removePathSegment(last);
            HttpUrl rebuilt = builder.build();
            return rebuilt != null ? rebuilt : url;
        }
        return url;
    }

    /**
     * Client dung chung cho ca app. Phai duoc khoi tao truoc qua
     * {@link #install(TokenStore)} trong {@code StudyYApplication}.
     */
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

    /**
     * Khoi tao client dung chung. Goi mot lan trong
     * {@code StudyYApplication.onCreate()}.
     */
    @NonNull
    public static ApiClient install(@NonNull TokenStore tokenStore) {
        ApiClient created = new ApiClient(
                resolveBaseUrl(Constants.BASE_URL),
                tokenStore,
                buildHttpClient()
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
    private static OkHttpClient buildHttpClient() {
        return new OkHttpClient.Builder()
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(Constants.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .callTimeout(Constants.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .build();
    }

    @NonNull
    private static HttpUrl resolveBaseUrl(@NonNull String raw) {
        String trimmed = raw.trim();
        // Bo '/' cuoi de addPathSegments() khong sinh ra '//' trong URL.
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        HttpUrl parsed = HttpUrl.parse(trimmed);
        if (parsed == null) {
            throw new IllegalArgumentException("API_BASE_URL không hợp lệ: " + raw);
        }
        return parsed;
    }

    @NonNull
    public HttpUrl getBaseUrl() {
        return baseUrl;
    }

    // ------------------------------------------------------------------ execute

    /**
     * Chay mot {@link ApiCall} blocking. Goi tu luong nen.
     *
     * @throws ApiException moi loi da duoc chuan hoa
     */
    @Nullable
    <T> T execute(@NonNull ApiCall<T> apiCall) throws ApiException {
        String tokenUsed = apiCall.isAuthenticated() ? tokenStore.getAccessToken() : null;

        Exchange<T> exchange = send(apiCall, tokenUsed);

        if (exchange.status == 401 && apiCall.isAuthenticated()) {
            // refreshAccessToken nem ApiException khi loi la tam thoi (mat mang,
            // timeout): luc do KHONG duoc xoa phien, neu khong nguoi dung se bi
            // dang xuat oan chi vi wifi chap chon.
            String refreshed = refreshAccessToken(tokenUsed);
            if (refreshed == null) {
                // Server tu choi refresh token: phien da chet that.
                tokenStore.clear();
                throw new ApiException(
                        ApiException.Kind.UNAUTHORIZED,
                        401,
                        exchange.message != null
                                ? exchange.message
                                : "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                );
            }
            // Goi lai dung mot lan voi token moi.
            exchange = send(apiCall, refreshed);
            if (exchange.status == 401) {
                // Vua refresh xong ma van 401: token moi cung bi tu choi.
                tokenStore.clear();
            }
        }

        return unwrap(apiCall, exchange);
    }

    /** Mot lan gui + doc response, chua xu ly 401. */
    @NonNull
    private <T> Exchange<T> send(@NonNull ApiCall<T> apiCall, @Nullable String accessToken)
            throws ApiException {

        Request request = buildRequest(apiCall, accessToken);

        okhttp3.Call call = httpClient.newCall(request);
        apiCall.attach(call);

        try (Response response = call.execute()) {
            int status = response.code();
            String rawBody = readBody(response.body());
            return new Exchange<>(status, rawBody);
        } catch (IOException e) {
            // OkHttp/Okio bao timeout bang InterruptedIOException("timeout"),
            // khong phai SocketTimeoutException, nen phai kiem tra ca hai.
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
        return message != null && message.toLowerCase(java.util.Locale.ROOT).contains("timeout");
    }

    @NonNull
    private Request buildRequest(@NonNull ApiCall<?> apiCall, @Nullable String accessToken) {
        HttpUrl url = baseUrl.newBuilder()
                .addPathSegments(apiCall.getPath())
                .build();

        Request.Builder builder = new Request.Builder()
                .url(url)
                .header(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON)
                // Backend/Cloudflare tu choi request khong co User-Agent ro rang.
                .header("Accept", "application/json")
                .header("User-Agent", "StudyY-Android");

        if (apiCall.isAuthenticated() && accessToken != null && !accessToken.isEmpty()) {
            builder.header(
                    Constants.HEADER_AUTHORIZATION,
                    Constants.BEARER_PREFIX + accessToken
            );
        }

        String method = apiCall.getMethod();
        JSONObject body = apiCall.getBody();

        if ("GET".equals(method)) {
            builder.get();
        } else if ("DELETE".equals(method)) {
            if (body == null) {
                builder.delete();
            } else {
                builder.delete(RequestBody.create(body.toString(), JSON_MEDIA_TYPE));
            }
        } else {
            String payload = body == null ? "{}" : body.toString();
            builder.method(method, RequestBody.create(payload, JSON_MEDIA_TYPE));
        }

        return builder.build();
    }

    @Nullable
    private static String readBody(@Nullable ResponseBody body) throws IOException {
        if (body == null) {
            return null;
        }
        // Khong bat IOException o day: timeout khi doc body phai di ra ngoai
        // de duoc phan loai thanh TIMEOUT thay vi NETWORK.
        return body.string();
    }

    /**
     * Boc envelope va map sang model.
     *
     * <p>Luu y: HTTP status va {@code success} la hai thu doc lap. Backend co the
     * tra 200 kem {@code success=false}, va loi 4xx cung co envelope day du de
     * lay {@code message} hien thi.
     */
    @Nullable
    private <T> T unwrap(@NonNull ApiCall<T> apiCall, @NonNull Exchange<T> exchange) throws ApiException {
        boolean httpOk = exchange.status >= 200 && exchange.status < 300;

        // Kiem tra HTTP status truoc khi parse: loi 4xx/5xx co the kem body
        // khong phai JSON (proxy, trang loi HTML) va van phai bao dung nhom loi
        // theo status, khong phai PARSE.
        if (!httpOk) {
            throw new ApiException(
                    ApiException.kindForStatus(exchange.status),
                    exchange.status,
                    exchange.message
            );
        }

        JSONObject envelope = parseEnvelope(exchange.rawBody);
        String message = envelope == null ? null : envelope.optString("message", null);
        if (message != null && message.trim().isEmpty()) {
            message = null;
        }

        if (envelope == null) {
            // 204 No Content hoac body rong: chap nhan voi endpoint khong tra du lieu.
            if (apiCall.getParser() == null) {
                return null;
            }
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    exchange.status,
                    "Máy chủ không trả về dữ liệu."
            );
        }

        boolean success = envelope.optBoolean("success", true);
        if (!success) {
            throw new ApiException(
                    // 2xx + success=false la loi nghiep vu, khong phai UNKNOWN.
                    ApiException.Kind.VALIDATION,
                    exchange.status,
                    message
            );
        }

        if (apiCall.getParser() == null) {
            return null;
        }

        if (!envelope.has("data") || envelope.isNull("data")) {
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    exchange.status,
                    message != null ? message : "Máy chủ không trả về dữ liệu mong đợi."
            );
        }

        JSONObject data = envelope.optJSONObject("data");
        if (data == null) {
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    exchange.status,
                    "Dữ liệu trả về không đúng định dạng mong đợi."
            );
        }

        try {
            return apiCall.getParser().parse(data);
        } catch (JSONException e) {
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    exchange.status,
                    "Dữ liệu trả về không đúng định dạng mong đợi.",
                    e
            );
        }
    }

    /**
     * Doc envelope neu body la JSON. Tra null khi body rong; nem
     * {@link ApiException#Kind#PARSE} khi body khong phai JSON nhung HTTP lai
     * bao thanh cong.
     */
    @Nullable
    private static JSONObject parseEnvelope(@Nullable String rawBody) throws ApiException {
        if (rawBody == null || rawBody.trim().isEmpty()) {
            return null;
        }
        try {
            return new JSONObject(rawBody);
        } catch (JSONException e) {
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    0,
                    "Máy chủ trả về dữ liệu không đúng định dạng.",
                    e
            );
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
     * @param staleToken token da dung trong request vua that bai
     * @return access token moi, hoac null neu **server tu choi** refresh token
     * @throws ApiException khi loi la tam thoi (mat mang, timeout) — caller
     *                      khong duoc xoa phien trong truong hop nay
     */
    @Nullable
    private String refreshAccessToken(@Nullable String staleToken) throws ApiException {
        synchronized (refreshLock) {
            String currentAccess = tokenStore.getAccessToken();
            if (currentAccess != null && !currentAccess.equals(staleToken)) {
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
     * Goi {@code POST /auth/refresh} bang mot request rieng, khong qua
     * {@link ApiCall} de tranh de quy vo han khi refresh cung tra 401.
     */
    @NonNull
    private RefreshOutcome requestRefresh(@NonNull String refreshToken) {
        HttpUrl url = baseUrl.newBuilder()
                .addPathSegments(Constants.PATH_REFRESH)
                .build();

        JSONObject payload = new JSONObject();
        try {
            payload.put("refreshToken", refreshToken);
        } catch (JSONException e) {
            return RefreshOutcome.rejected();
        }

        Request request = new Request.Builder()
                .url(url)
                .post(RequestBody.create(payload.toString(), JSON_MEDIA_TYPE))
                .header(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON)
                .header("Accept", "application/json")
                .header("User-Agent", "StudyY-Android")
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                // 401/403: server tu choi. 5xx: loi phia server, con thu lai duoc.
                return response.code() >= 500
                        ? RefreshOutcome.transientFailure()
                        : RefreshOutcome.rejected();
            }
            String raw = readBody(response.body());
            if (raw == null) {
                return RefreshOutcome.transientFailure();
            }
            JSONObject envelope = new JSONObject(raw);
            if (!envelope.optBoolean("success", false)) {
                return RefreshOutcome.rejected();
            }
            JSONObject data = envelope.optJSONObject("data");
            if (data == null) {
                return RefreshOutcome.transientFailure();
            }
            return RefreshOutcome.success(AuthSession.fromJson(data));
        } catch (IOException e) {
            // Mat mang / timeout: khong ket luan duoc la phien da chet.
            return RefreshOutcome.transientFailure();
        } catch (JSONException e) {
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

    /** Ket qua tho cua mot lan gui: status + body nguyen van. */
    private static final class Exchange<T> {
        final int status;
        @Nullable final String rawBody;
        @Nullable final String message;

        Exchange(int status, @Nullable String rawBody) {
            this.status = status;
            this.rawBody = rawBody;
            this.message = extractMessage(rawBody);
        }

        @Nullable
        private static String extractMessage(@Nullable String rawBody) {
            if (rawBody == null || rawBody.trim().isEmpty()) {
                return null;
            }
            try {
                return new JSONObject(rawBody).optString("message", null);
            } catch (JSONException e) {
                return null;
            }
        }
    }
}
