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
 * Điểm duy nhất chịu trách nhiệm giao tiếp với Backend, sử dụng thư viện Retrofit + Gson 
 * để thiết lập cấu hình HTTP.
 *
 * <h2>Nhiệm vụ chính của lớp này</h2>
 * <ul>
 *   <li>Gắn Header {@code Authorization: Bearer <accessToken>} vào các request cần xác thực
 *   (dựa vào danh sách {@code PUBLIC_PATHS}).</li>
 *   <li>Bóc tách vỏ bọc {@code ApiResponse} ({success, message, data}) để lấy ra data thực sự.</li>
 *   <li>Khi gặp lỗi 401 (Hết hạn Token), tự động gọi API Refresh Token <strong>MỘT LẦN DUY NHẤT</strong>
 *   để lấy Token mới, sau đó thử gọi lại API vừa bị lỗi. Các API khác gọi cùng lúc 
 *   cũng sẽ dùng chung một lần refresh đó (cơ chế single-flight).</li>
 *   <li>Chuẩn hóa mọi lỗi (Lỗi mạng, Lỗi server 500, Lỗi Parser...) thành một ngoại lệ
 *   duy nhất là ApiException.</li>
 * </ul>
 *
 * <h2>Lưu ý</h2>
 * <p>Timeout được thiết lập cao (15s connect / 30s read) vì Server backend có thể phản
 *   hồi chậm khi mạng 3G/4G yếu. Việc đặt timeout quá ngắn có thể khiến người dùng 
 *   bị báo lỗi mạng dù Server vẫn đang xử lý chưa xong.
 */
public final class ApiClient {

    private static volatile ApiClient instance;

    private static volatile Runnable sessionExpiredListener;

    /** Tài khoản bị quản trị viên khóa: nhận câu thông báo của server. */
    private static volatile java.util.function.Consumer<String> accountLockedListener;

    /** Lần làm mới token gần nhất bị từ chối vì khóa tài khoản (câu của server), ngược lại null. */
    private volatile String accountLockedMessage;

    /**
     * Danh sách các đường dẫn API KHÔNG yêu cầu xác thực (Public Endpoint).
     * Danh sách này BẮT BUỘC phải khớp với cấu hình permitAll trong SecurityConfig ở phía Server.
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


    /**
     * Constructor cấu hình cho Retrofit qua retrofitBuilder.
     *
     * <p>Tạo ra một đối tượng do Retrofit triển khai để khi gọi hàm trong api thì nó sẽ tự động
     * dựa vào annotation tạo ra một call tương ứng.
     *
     * <p>Tạo apiservice đóng gói các API thành các apicall. Qua apicall ta mới tạo một Call mới
     * của Retrofit và truyền cho apiclient để mà thực thi tiếp.
     */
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

    // ------------------------------------------------------------- khởi tạo

    @NonNull
    static ApiClient create(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore) {
        return new ApiClient(normalize(baseUrl), tokenStore, buildHttpClient(tokenStore));
    }

    /**
     * Tương tự hàm create() phía trên nhưng cho phép truyền OkHttpClient tự chế.
     * Thường dùng khi viết Unit Test để thiết lập Timeout rất ngắn thay vì phải chờ 30 giây.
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
     * Bổ sung dấu '/' ở cuối đường dẫn (nếu thiếu).
     * Bắt buộc giữ lại dấu '/' vì Retrofit coi baseUrl là một thư mục.
     * Nếu không có '/', Retrofit sẽ báo lỗi IllegalArgumentException ngay lúc khởi tạo.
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

    /**
     * khởi tạo một instance chứa địa chỉ url của server
     * và tạo đối tượng okhttp dựa trên tokenstore
     */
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

    /** Dùng riêng trong Unit Test: Thay client hiện tại bằng client trỏ về MockWebServer. */
    static void setInstanceForTest(@Nullable ApiClient client) {
        instance = client;
    }

    /**
     * Dùng cho Unit Test (ở các package khác).
     * Khởi tạo client trỏ đến MockWebServer mà không cần truyền Android Context.
     */
    @NonNull
    public static ApiClient installForTest(@NonNull HttpUrl baseUrl, @NonNull TokenStore tokenStore) {
        ApiClient created = create(baseUrl, tokenStore);
        instance = created;
        return created;
    }

    /** Dọn dẹp instance client sau khi chạy xong Unit Test. */
    public static void clearForTest() {
        instance = null;
    }

    @NonNull
    private static OkHttpClient buildHttpClient(@NonNull TokenStore tokenStore) {
        return new OkHttpClient.Builder()
                //thời gian tối đa để thiết lập kết nối
                .connectTimeout(Constants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                //thời gian tối đa để đọc dữ liệu
                .readTimeout(Constants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                //thời gian tối đa để gửi dữ liệu
                .writeTimeout(Constants.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                //giới hạn thời gian tổng cho một request
                .callTimeout(Constants.CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)

                .retryOnConnectionFailure(true)

                //xử lý header chung
                .addInterceptor(new JsonHeadersInterceptor())
                //xử lý access token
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

    /** Trả về đối tượng Retrofit Api thuần — chỉ nên dùng trong các file tầng Network và Test. */
    @NonNull
    StudyYApi rawApi() {
        return api;
    }

    /** Trả về Facade ApiService — Đây mới là đối tượng mà tầng ViewModel/Repository gọi tới. */
    @NonNull
    public ApiService api() {
        return service;
    }

    // ------------------------------------------------------------- interceptors

    /**
     * Interceptor gắn Header chung cho tất cả các Request bay lên.
     *
     * <ul>
     *   <li>{@code Content-Type}: cho server biết dữ liệu gửi lên có định dạng JSON.</li>
     *   <li>{@code Accept}: cho server biết ứng dụng mong muốn nhận JSON.</li>
     *   <li>{@code User-Agent}: thông tin nhận diện ứng dụng gửi request.</li>
     * </ul>
     */
    private static final class JsonHeadersInterceptor implements Interceptor {
        @NonNull
        @Override
        public okhttp3.Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request().newBuilder()
                    .header(Constants.HEADER_CONTENT_TYPE, Constants.CONTENT_TYPE_JSON)
                    // Cấu hình Header này để Backend/Cloudflare không chặn Request từ thiết bị di động
                    .header("Accept", "application/json")
                    .header("User-Agent", "StudyY-Android")
                    .build();
            //sau khi chỉnh sửa request xong, tới bước tiếp theo của okhttp tức authinterceptor
            return chain.proceed(request);
        }
    }

    /**
     * Interceptor gắn Access Token (Bearer) vào Request (với những API cần xác thực).
     *
     * <p>Lưu ý quan trọng: Luôn đọc Token tại thời điểm gửi Request đi, KHÔNG đọc lúc khởi tạo ApiCall.
     * Vì lỡ có gọi refresh token xong, gọi lại ApiCall thì interceptor vẫn lấy được Token mới nhất.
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

            //Authorization: Bearer token
            Request authorized = request.newBuilder()
                    .header(
                            Constants.HEADER_AUTHORIZATION,
                            Constants.BEARER_PREFIX + token
                    )
                    .build();
            return chain.proceed(authorized);
        }
    }

    /** Cắt và lấy đường dẫn tương đối (Path) so với BaseUrl. Ví dụ: "auth/login". */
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
        return PUBLIC_PATHS.contains(path)
                || path.equals("public/tests")
                || path.startsWith("public/tests/");
    }

    // ------------------------------------------------------------------ execute

    /**
     * Thực thi chặn luồng (blocking) một lời gọi ApiCall. Chỉ gọi hàm này từ Luồng nền (Background).
     *
     * @throws ApiException Bất kì lỗi nào đều được ném ra ngoài dưới dạng chuẩn của ApiException.
     */
    @Nullable
    <T> T execute(@NonNull ApiCall<T> apiCall) throws ApiException {
        // Lưu lại Token đã dùng ở lần gửi đầu tiên, để biết được lát nữa lỡ có ai Refresh 
        // Token xong thì đem so sánh (nếu giống nghĩa là chưa ai refresh, nếu khác là đã bị refresh rồi).
        boolean isAuthenticated = apiCall.isAuthenticated();
        String tokenUsed = isAuthenticated ? tokenStore.getAccessToken() : null;

        Response<ApiResponse<T>> response = send(apiCall.newCall(), apiCall);

        if (response.code() == 401 && isAuthenticated) {
            int status = response.code();
            String backendMessage = messageOf(response);
            closeQuietly(response);   

            // Hàm refreshAccessToken sẽ ném ra ApiException nếu bị rớt mạng hay timeout.
            // Trong trường hợp rớt mạng, KHÔNG ĐƯỢC xoá Token và KHÔNG đưa user về Login.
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

            // Đã có Token mới, thử gọi API một lần duy nhất với Token đó.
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
     * Phiên làm việc đã chết hoàn toàn trên máy chủ.
     * Hàm này xóa Token ở Local (trong máy) rồi chạy Listener để đá người dùng ra màn hình Đăng Nhập.
     * Lưu ý: Nó chạy ở luồng Background nên Listener tự đẩy UI update lên MainThread.
     */
    private void expireSession() {
        tokenStore.clear();
        String locked = accountLockedMessage;
        accountLockedMessage = null;
        java.util.function.Consumer<String> lockedListener = accountLockedListener;
        if (locked != null && lockedListener != null) {
            lockedListener.accept(locked);
            return;
        }
        Runnable listener = sessionExpiredListener;
        if (listener != null) {
            listener.run();
        }
    }

    /** 
     * Đặt Listener ở MainActivity. Bắt buộc truyền null khi Activity bị Hủy (onDestroy) 
     * để tránh bị Memory Leak (treo rác bộ nhớ). 
     */
    public static void setSessionExpiredListener(@Nullable Runnable listener) {
        sessionExpiredListener = listener;
    }

    /** Như {@link #setSessionExpiredListener} nhưng cho trường hợp tài khoản bị khóa. */
    public static void setAccountLockedListener(@Nullable java.util.function.Consumer<String> listener) {
        accountLockedListener = listener;
    }

    /**
     * Thực hiện gửi request đi.
     * Cần nhúng call vào trong ApiCall để bất cứ lúc nào giao diện bị tắt, 
     * nó có thể gọi hàm ApiCall.cancel() để ngưng việc gửi mạng này lại.(chạy detach)
     */
    @NonNull
    private <T> Response<ApiResponse<T>> send(
            @NonNull Call<ApiResponse<T>> call,
            @NonNull ApiCall<T> apiCall
    ) throws ApiException {
        //báo cho apiCall rằng nó đang chạy
        apiCall.attach(call);
        try {
            return call.execute();
        } catch (RuntimeException e) {
            // Thư viện GSON có thể văng các lỗi JsonSyntaxException / JsonIOException
            // nếu cấu trúc Model không map đúng với JSON của API trả về.
            // Phải bắt lỗi này và đóng gói thành PARSE Error, nếu không app sẽ bị Crash (RuntimeException).
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    0,
                    "Dữ liệu trả về không đúng định dạng mong đợi.",
                    e
            );
        } catch (IOException e) {
            if (e instanceof MalformedJsonException) {
                // Lỗi bị cắt xén gói tin JSON giữa chừng do đường truyền (Lỗi format, không phải lỗi mạng).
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

    /** Kiểm tra xem lỗi IOException này có thực chất là lỗi Hết thời gian chờ (Timeout) hay không. */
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
     * Bóc lớp vỏ Envelope (tháo ApiResponse) và map sang kiểu dữ liệu đích (Model).
     *
     * <p>Lưu ý: Mã lỗi HTTP (như 200, 400) và trường cờ {@code success} trong JSON body hoàn toàn độc lập!
     * Server có thể trả về HTTP 200 OK nhưng body ghi là {@code success = false},
     * hoặc lỗi HTTP 400 nhưng Body vẫn chứa chuỗi JSON có trường {@code message} để in lỗi.
     */
    @Nullable
    private <T> T unwrap(
            @NonNull ApiCall<T> apiCall,
            @NonNull Response<ApiResponse<T>> response
    ) throws ApiException {

        int status = response.code();
        boolean httpOk = response.isSuccessful();

        // BẮT BUỘC kiểm tra HTTP Status trước khi đọc Body.
        // Vì nếu dính lỗi Proxy hay Cloudflare trả về trang lỗi HTML thay vì JSON (lỗi 4xx/5xx),
        // thì ta phải ném đúng lỗi Status Error chứ không phải lỗi Parse Data.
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

        // Lỗi HTTP 204 No Content: Báo hiệu API thực thi thành công nhưng Server rỗng Body trả về.
        // Retrofit sẽ parse ra body là Null. Vẫn chấp nhận được nếu ApiCall cấu hình là expectData = false.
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
                    // Lỗi Logic Nghiệp Vụ: Status 2xx nhưng Body báo success = false.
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

    /** Đọc giá trị trường {@code message} trong chuỗi JSON lỗi. Trả về Null nếu body trống hoặc parse thất bại. */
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
     * Yêu cầu Backend cấp phát Access Token mới khi cái cũ hết hạn (Mã 401).
     *
     * <p>Chạy theo nguyên tắc Single-Flight (Tránh đụng độ luồng khi refresh đồng loạt).
     * Nếu 2, 3 request cùng văng lỗi 401: 
     * request nào chạy đến đây khóa Thread trước thì sẽ gọi API refresh. 
     * Mấy request sau đứng chờ, khi cái đầu làm xong thì lập tức xài luôn Token mới 
     * (thay vì dẫm chân lên nhau, rotate token 2 lần khiến cả 2 đều hỏng token).
     *
     * @return Trả về Access Token mới vừa xin được. Hoặc Null nếu Server ĐÃ TỪ CHỐI cái Token cũ.
     * @throws ApiException Trả về Lỗi Network nếu chỉ là rớt mạng tạm thời, lúc đó ĐỪNG CÓ xóa phiên đăng nhập.
     */
    @Nullable
    private String refreshAccessToken(@Nullable String staleAccess) throws ApiException {
        synchronized (refreshLock) {
            String currentAccess = tokenStore.getAccessToken();
            if (currentAccess != null && !currentAccess.equals(staleAccess)) {
                // Thấy Token trong máy khác với Token lỗi (staleAccess) truyền vào
                // Nghĩa là một luồng khác đã gọi refresh thành công trong lúc hàm này đứng đợi Khóa.
                // Lấy luôn Token đó ra xài.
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
     * Gọi API POST /auth/refresh bằng một cái Call RIÊNG BIỆT (bắn chay).
     * Tuyệt đối không qua hệ thống ApiCall ở trên, nếu không nó sẽ bị vòng lặp vô tận (đệ quy) 
     * nếu hàm /auth/refresh này lại bắn ra lỗi 401 nữa.
     *
     * <p>Đường dẫn này thuộc PUBLIC_PATHS nên AuthInterceptor sẽ lướt qua, không gắn Header Bearer,
     * thay vào đó RefreshToken sẽ nằm trong Body.
     */
    @NonNull
    private RefreshOutcome requestRefresh(@NonNull String refreshToken) {
        Call<ApiResponse<AuthSession>> call =
                api.refresh(new RefreshTokenBody(refreshToken));

        accountLockedMessage = null;
        try {
            Response<ApiResponse<AuthSession>> response = call.execute();

            if (!response.isSuccessful()) {
                if (response.code() == 403) {
                    // Làm mới token chỉ trả 403 khi tài khoản bị khóa.
                    String message = messageOf(response);
                    accountLockedMessage = message != null
                            ? message
                            : "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.";
                }
                closeQuietly(response);
                // 401/403: Server đã từ chối thẳng thừng.
                // >= 500: Máy chủ bị treo tạm thời, có thể thử lại sau.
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
            // Rớt mạng / Timeout: Chưa thể kết luận là tài khoản đã hết hạn nên không xóa.
            return RefreshOutcome.transientFailure();
        }
    }

    /** Struct chứa kết quả trả về của 1 lần gọi API Refresh Token. */
    private static final class RefreshOutcome {
        @Nullable final AuthSession session;
        /** Flag báo hiệu lỗi tạm thời (Rớt mạng/ Server 500). Gặp cờ này thì KHÔNG được xóa phiên đăng nhập. */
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
