package com.doan.studyy.features.auth.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;
import androidx.core.content.ContextCompat;

import com.doan.studyy.core.utils.Constants;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import java.util.concurrent.Executor;

/**
 * Lấy Google ID token bằng Credential Manager (Android 4.4+, không cần
 * {@code GoogleSignInClient} cũ).
 *
 * <p>ID token trả về có {@code aud} = Web Client ID. Backend kiểm tra chữ ký
 * bằng JWKS của Google và so {@code aud} với cấu hình
 * {@code app.google.client-id}, nên <strong>bắt buộc</strong> truyền đúng Web Client ID —
 * dùng Client ID dạng "Android" sẽ bị từ chối.
 *
 * <p>Đây là lớp duy nhất chạm vào Credential Manager. Kết quả trả về qua
 * {@link Callback} trên main thread, giống mọi callback Android khác.
 *
 * <h2>Vì sao phải có watchdog</h2>
 * <p>Credential Manager trên Android 14+ <strong>ủy thác</strong> việc chọn tài khoản cho
 * dịch vụ của hệ điều hành. Máy vivo cài {@code com.vivo.credentialmanager}
 * làm provider mặc định, và tiến trình đó bị hệ thống kill ngay khi khởi động
 * ({@code am_kill: ... error during init}). Khi dịch vụ chết trước khi trả kết
 * quả, {@code getCredentialAsync} <strong>không bao giờ</strong> gọi callback — không kết
 * quả, không lỗi. Nếu không có watchdog thì nút Google bị disable vĩnh viễn và
 * người dùng không nhận được bất kỳ phản hồi nào.
 *
 * <p>Watchdog chỉ báo "provider không phản hồi" khi <strong>app đang ở foreground</strong>:
 * nếu bảng chọn tài khoản thật sự đang mở thì activity của app đã bị pause, và
 * watchdog chỉ chờ thêm thay vì báo lỗi oan.
 */
public final class GoogleSignInClient {

    private static final String TAG = "GoogleSignIn";

    /**
     * Chờ provider tối đa bao lâu khi app vẫn đang ở foreground.
     *
     * <p>Bảng chọn tài khoản thật sự hiện ra trong khoảng ~1 giây; 4 giây là
     * đủ để loại bỏ độ trễ mạng và vẫn đủ ngắn để người dùng không phải chờ.
     */
    private static final long PROVIDER_TIMEOUT_MILLIS = 4_000L;

    /** Chu kỳ kiểm tra lại trạng thái foreground. */
    private static final long PROVIDER_POLL_MILLIS = 1_000L;

    /**
     * Chờ thêm bao lâu sau khi bảng chọn đã đóng mà chưa có kết quả.
     *
     * <p>Callback của Credential Manager và sự kiện activity resume không đến
     * cùng một lúc; 1,5 giây đủ để không cắt ngang một kết quả hợp lệ.
     */
    private static final long PROVIDER_CLOSE_GRACE_MILLIS = 1_500L;

    /**
     * Tổng thời gian tối đa cho một lần chọn tài khoản.
     *
     * <p>Provider còn sống thì activity của app bị pause, watchdog chỉ chờ
     * tiếp. Con số này chỉ để không chờ vô hạn khi máy rơi vào trạng thái lạ.
     */
    private static final long PROVIDER_MAX_WAIT_MILLIS = 90_000L;

    /** Kết quả trả về cho Fragment. */
    public interface Callback {

        /** Có ID token để đổi sang phiên StudyY. */
        void onToken(@NonNull String idToken);

        /**
         * Người dùng đóng bảng chọn tài khoản. Không phải lỗi — không hiện
         * thông báo đỏ.
         */
        void onCancelled();

        /** Lỗi thật: chưa cấu hình, máy không có Google Play Services, ... */
        void onError(@NonNull String message);

        /**
         * Credential Manager không trả về kết quả nào.
         *
         * <p>Dấu hiệu của provider bị hệ thống kill (xem javadoc lớp). Người
         * gọi nên chuyển sang đường khác — {@link LegacyGoogleSignIn} — thay vì
         * báo lỗi.
         *
         * <p>Mặc định báo lỗi để lớp cũ vẫn biên dịch và hành xử an toàn.
         */
        default void onProviderUnavailable() {
            onError("Không mở được bảng chọn tài khoản Google. Vui lòng thử lại.");
        }
    }

    /** Cách biết app còn ở foreground (bảng chọn tài khoản chưa mở). */
    public interface Visibility {

        /** True khi activity của app đang hiện. */
        boolean isAppVisible();
    }

    /** Executor chạy callback: main thread, vì Fragment cập nhật view trong đó. */
    private final Executor callbackExecutor;

    private final Context appContext;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public GoogleSignInClient(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
        this.callbackExecutor = ContextCompat.getMainExecutor(appContext);
    }

    /** True khi đã build kèm Web Client ID. */
    public static boolean isConfigured() {
        return Constants.GOOGLE_WEB_CLIENT_ID != null
                && !Constants.GOOGLE_WEB_CLIENT_ID.trim().isEmpty();
    }

    /**
     * Mở bảng chọn tài khoản Google.
     *
     * <p>Gọi từ main thread. Callback được gọi <strong>đúng một lần</strong>, trên main
     * thread.
     *
     * <p>Không có thông tin về foreground: watchdog coi như app vẫn hiện, phù
     * hợp khi gọi từ một Fragment đang resumed.
     */
    public void requestIdToken(@NonNull Callback callback) {
        requestIdToken(callback, () -> true);
    }

    /**
     * Mở bảng chọn tài khoản Google, có watchdog biết app còn hiện hay không.
     *
     * @param visibility dùng để phân biệt "provider chết" với "bảng chọn đang
     *                   mở" — xem javadoc lớp.
     */
    public void requestIdToken(@NonNull Callback callback,
                               @NonNull Visibility visibility) {

        if (!isConfigured()) {
            callback.onError(
                    "Đăng nhập Google chưa được cấu hình trong bản build này.");
            return;
        }

        Attempt attempt = new Attempt(callback, visibility);
        attempt.start();
    }

    /**
     * Một lần xin token: gửi request, chạy watchdog, và đảm bảo callback chỉ
     * bắn một lần.
     */
    private final class Attempt implements CredentialManagerCallback<
            GetCredentialResponse, GetCredentialException> {

        @NonNull private final Callback callback;
        @NonNull private final Visibility visibility;

        private final long startedAt = System.currentTimeMillis();

        /** Đã trả kết quả hay chưa; chặn callback bắn hai lần. */
        private boolean delivered;

        /** Thời điểm app bị đẩy xuống background; 0 = chưa từng. */
        private long hiddenAt;

        /**
         * Thời điểm bắt đầu cho phép kết luận "bảng chọn đã đóng mà không trả
         * kết quả"; 0 = chưa lên lịch.
         */
        private long closeGraceFrom;

        Attempt(@NonNull Callback callback, @NonNull Visibility visibility) {
            this.callback = callback;
            this.visibility = visibility;
        }

        void start() {

            CredentialManager manager = CredentialManager.create(appContext);

            // "Sign in with Google": bảng chọn tài khoản đầy đủ của Google
            // (mọi tài khoản trên máy + "Thêm tài khoản khác"), giống nút
            // "Tiếp tục với Google" của các app lớn. Khác GetGoogleIdOption, nó
            // không phụ thuộc vào việc tài khoản đã từng cấp quyền cho app.
            GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(
                    Constants.GOOGLE_WEB_CLIENT_ID).build();

            GetCredentialRequest request = new GetCredentialRequest.Builder()
                    .addCredentialOption(option)
                    .build();

            manager.getCredentialAsync(
                    appContext,
                    request,
                    null,
                    callbackExecutor,
                    this
            );

            mainHandler.postDelayed(watchdog, PROVIDER_POLL_MILLIS);
        }

        /**
         * Theo dõi ba tình huống, mỗi tình huống có hạn riêng:
         *
         * <ol>
         *   <li>Bảng chọn <strong>không bao giờ mở</strong>: sau {@link #PROVIDER_TIMEOUT_MILLIS}
         *       vẫn còn ở foreground — chuyển sang Google Sign-In cũ ngay.</li>
         *   <li>Bảng chọn <strong>mở rồi đóng mà không trả kết quả</strong>: app bị đẩy
         *       xuống background rồi quay lại foreground. Đây là ca của vivo:
         *       {@code com.vivo.credentialmanager} bị kill ngay sau khi khởi động nên
         *       activity của nó hiện ra rồi biến mất, không có callback nào.
         *       Chỉ chờ thêm {@link #PROVIDER_CLOSE_GRACE_MILLIS} để bắt một
         *       kết quả về muộn, rồi chuyển sang đường dự phòng.</li>
         *   <li>Bảng chọn đang mở thật và người dùng đang chọn: chỉ cắt sau
         *       {@link #PROVIDER_MAX_WAIT_MILLIS}.</li>
         * </ol>
         *
         * <p>Trước đây tình huống 2 cũng bị xử lý như tình huống 3 (chờ 90
         * giây), nên trên vivo người dùng bấm "Đăng nhập với Google" và không
         * thấy gì xảy ra suốt hơn một phút.
         */
        private final Runnable watchdog = new Runnable() {
            @Override
            public void run() {

                if (delivered) {
                    return;
                }

                long now = System.currentTimeMillis();
                long waited = now - startedAt;
                boolean visible = visibility.isAppVisible();

                if (!visible) {
                    if (hiddenAt == 0) {
                        hiddenAt = now;
                    }
                } else if (hiddenAt != 0 && closeGraceFrom == 0) {
                    // Vừa quay lại foreground mà chưa có kết quả: bảng chọn đã
                    // đóng. Chờ một nhịp ngắn cho callback về muộn.
                    closeGraceFrom = now;
                }

                if (closeGraceFrom != 0
                        && now - closeGraceFrom >= PROVIDER_CLOSE_GRACE_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                if (waited >= PROVIDER_MAX_WAIT_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                if (hiddenAt == 0 && waited >= PROVIDER_TIMEOUT_MILLIS) {
                    deliverUnavailable();
                    return;
                }

                mainHandler.postDelayed(this, PROVIDER_POLL_MILLIS);
            }
        };

        private void deliverUnavailable() {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            Log.w(TAG, "Credential Manager khong tra ket qua trong "
                    + (System.currentTimeMillis() - startedAt) + "ms "
                    + "(provider cua he dieu hanh co the da bi kill)");
            callback.onProviderUnavailable();
        }

        @Override
        public void onResult(@NonNull GetCredentialResponse result) {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            handleResult(result, callback);
        }

        @Override
        public void onError(@NonNull GetCredentialException e) {
            if (delivered) {
                return;
            }
            delivered = true;
            mainHandler.removeCallbacks(watchdog);
            handleError(e, callback);
        }
    }

    private static void handleResult(
            @NonNull GetCredentialResponse result,
            @NonNull Callback callback
    ) {

        if (!(result.getCredential() instanceof CustomCredential)) {
            callback.onError("Google trả về dữ liệu không nhận dạng được.");
            return;
        }

        CustomCredential credential = (CustomCredential) result.getCredential();

        if (!GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                .equals(credential.getType())) {
            callback.onError("Google trả về dữ liệu không nhận dạng được.");
            return;
        }

        try {
            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(credential.getData());

            String idToken = googleCredential.getIdToken();

            if (idToken == null || idToken.isEmpty()) {
                callback.onError("Google không trả về mã đăng nhập. Vui lòng thử lại.");
                return;
            }

            callback.onToken(idToken);

        } catch (RuntimeException e) {
            // createFrom ném IllegalArgumentException khi payload không đúng
            // định dạng. Log lại để còn dấu vết khi debug.
            Log.w(TAG, "khong doc duoc GoogleIdTokenCredential", e);
            callback.onError("Không đọc được thông tin tài khoản Google.");
        }
    }

    private static void handleError(
            @NonNull GetCredentialException e,
            @NonNull Callback callback
    ) {

        if (e instanceof GetCredentialCancellationException) {
            callback.onCancelled();
            return;
        }

        if (e instanceof NoCredentialException) {
            // Không được kết luận ngay là máy không có tài khoản Google.
            //
            // Trên một số máy vivo/OriginOS, Credential Manager ủy thác cho
            // provider OEM. Provider có thể trả NoCredentialException dù tài
            // khoản Google vẫn tồn tại và Google Play Services vẫn sẵn sàng.
            // Nếu hiện thông báo ngay tại đây, người dùng sẽ không bao giờ
            // được chuyển sang màn chọn account quen thuộc của Google.
            //
            // Báo cho LoginFragment dùng đường Google Sign-In cũ. Đường này
            // nói trực tiếp với Google Play Services và sẽ tự mở account
            // picker; nếu GMS thực sự thiếu/lỗi, callback legacy sẽ trả mã
            // status cụ thể (1, 2, 10...) để hiện thông báo đúng.
            callback.onProviderUnavailable();
            return;
        }

        Log.w(TAG, "Credential Manager loi: " + e.getClass().getSimpleName(), e);
        callback.onError("Đăng nhập Google thất bại. Vui lòng thử lại.");
    }
}
