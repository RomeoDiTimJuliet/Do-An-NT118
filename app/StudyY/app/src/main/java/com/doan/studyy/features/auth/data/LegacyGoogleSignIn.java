package com.doan.studyy.features.auth.data;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.doan.studyy.core.utils.Constants;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;

/**
 * Lấy Google ID token qua {@code play-services-auth} (Google Sign-In SDK cũ).
 *
 * <h2>Vì sao vẫn cần đường này</h2>
 * <p>Credential Manager (xem {@link GoogleSignInClient}) là API hiện đại, nhưng
 * trên Android 14+ nó <strong>ủy thác</strong> cho dịch vụ chọn tài khoản của hệ điều hành.
 * Máy vivo (OriginOS) cài {@code com.vivo.credentialmanager} làm provider mặc định,
 * và trên máy người dùng tiến trình đó bị hệ thống kill ngay khi khởi động:
 *
 * <pre>
 * wm_create_activity: [...com.vivo.credentialmanager/.CredentialSelectorActivity...]
 * am_wtf: Exception thrown launching activities in ProcessRecord{...}
 * am_kill: [0,21494,com.vivo.credentialmanager,0,error during init]
 * </pre>
 *
 * <p>Dịch vụ chết trước khi có kết quả nên {@code getCredentialAsync} không bao giờ
 * gọi callback: không có bảng chọn tài khoản, không có lỗi, nút Google bị
 * disable vĩnh viễn. Lỗi của OEM, nhưng app phải chịu được.
 *
 * <h2>Vì sao đường này tránh được lỗi đó</h2>
 * <p>Google Sign-In cũ nói thẳng với Google Play Services
 * ({@code com.google.android.gms}) bằng intent
 * {@code com.google.android.gms.auth.api.signin.ui.SignInActivity}, không đi qua
 * provider credential của OEM. Trên máy có GMS thật thì đây là đường ổn định
 * nhất.
 *
 * <h2>Điều kiện cấu hình</h2>
 * <p>Giống Credential Manager: cần một <strong>OAuth client dạng Android</strong> trong
 * Google Cloud Console, khai báo đúng {@code applicationId} ({@code com.doan.studyy})
 * và SHA-1 của khóa ký APK. Thiếu SHA-1 thì Google trả status 10
 * ({@code DEVELOPER_ERROR}) — {@link #describeStatus(int)} nói rõ việc phải làm.
 */
public final class LegacyGoogleSignIn {

    /** Người dùng đóng bảng chọn tài khoản. Không phải lỗi. */
    public static final int STATUS_CANCELLED = 12501;

    /** Cấu hình OAuth trong Google Cloud Console chưa đúng (thường là thiếu SHA-1). */
    public static final int STATUS_DEVELOPER_ERROR = 10;

    /** Máy không có Google Play Services, hoặc quá cũ. */
    public static final int STATUS_SERVICE_MISSING = 1;
    public static final int STATUS_SERVICE_VERSION_UPDATE_REQUIRED = 2;

    private LegacyGoogleSignIn() {
        throw new AssertionError("No instance for LegacyGoogleSignIn");
    }

    /**
     * Intent mở bảng chọn tài khoản Google.
     *
     * <p>{@code requestIdToken(Web Client ID)} để ID token trả về có {@code aud} đúng với
     * cấu hình {@code app.google.client-id} của backend. Dùng Client ID dạng
     * "Android" sẽ bị server từ chối.
     */
    @NonNull
    public static Intent signInIntent(@NonNull Context context) {
        return client(context).getSignInIntent();
    }

    @NonNull
    public static GoogleSignInClient client(@NonNull Context context) {

        GoogleSignInOptions options = new GoogleSignInOptions.Builder(
                GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestIdToken(Constants.GOOGLE_WEB_CLIENT_ID)
                .requestEmail()
                .build();

        return GoogleSignIn.getClient(context, options);
    }

    /**
     * Đọc ID token từ kết quả trả về của {@code SignInActivity}.
     *
     * <p>Gọi trên main thread: {@code GoogleSignIn.getSignedInAccountFromIntent}
     * trả về {@code Task}, và các listener mặc định chạy trên main thread —
     * đúng như mọi callback Android khác.
     */
    @NonNull
    public static com.google.android.gms.tasks.Task<com.google.android.gms.auth.api.signin.GoogleSignInAccount>
    accountFrom(@NonNull Intent data) {
        return GoogleSignIn.getSignedInAccountFromIntent(data);
    }

    /**
     * Mã status của {@link ApiException}.
     *
     * <p>Trả 0 khi ngoại lệ không phải {@code ApiException} (lỗi khác: intent
     * hỏng, GMS trả về dữ liệu lạ...).
     */
    public static int statusOf(@NonNull Exception error) {
        if (error instanceof ApiException) {
            return ((ApiException) error).getStatusCode();
        }
        return 0;
    }

    /**
     * Câu thông báo cho người dùng theo mã status.
     *
     * <p>Tách khỏi Fragment để test được trên JVM — xem
     * {@code LegacyGoogleSignInTest}. Câu chữ phải nói <strong>việc phải làm</strong>, không
     * chỉ "đã xảy ra lỗi".
     */
    @NonNull
    public static String describeStatus(int status) {

        switch (status) {

            case STATUS_CANCELLED:
                return "Bạn đã huỷ đăng nhập Google.";

            case STATUS_DEVELOPER_ERROR:
                return "Cấu hình Google chưa đúng: ứng dụng chưa được đăng ký "
                        + "(package + SHA-1) trong Google Cloud Console.";

            case STATUS_SERVICE_MISSING:
                return "Máy không có Google Play Services nên không đăng nhập "
                        + "Google được. Hãy dùng email hoặc số điện thoại.";

            case STATUS_SERVICE_VERSION_UPDATE_REQUIRED:
                return "Google Play Services trên máy quá cũ. Hãy cập nhật rồi thử lại.";

            default:
                return "Đăng nhập Google thất bại (mã " + status + "). Vui lòng thử lại.";
        }
    }

    /** True khi lỗi này có thể do cấu hình/GMS chứ không phải người dùng hủy. */
    public static boolean isRecoverableByOtherProvider(int status) {
        return status != STATUS_CANCELLED;
    }
}
