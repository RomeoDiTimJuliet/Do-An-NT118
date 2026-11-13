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
 * Lay Google ID token qua `play-services-auth` (Google Sign-In SDK cu).
 *
 * <h3>Vi sao van can duong nay</h3>
 * <p>Credential Manager (xem {@link GoogleSignInClient}) la API hien dai, nhung
 * tren Android 14+ no **uy thac** cho dich vu chon tai khoan cua he dieu hanh.
 * May vivo (OriginOS) cai `com.vivo.credentialmanager` lam provider mac dinh,
 * va tren may nguoi dung tien trinh do bi he thong kill ngay khi khoi dong:
 *
 * <pre>
 * wm_create_activity: [...com.vivo.credentialmanager/.CredentialSelectorActivity...]
 * am_wtf: Exception thrown launching activities in ProcessRecord{...}
 * am_kill: [0,21494,com.vivo.credentialmanager,0,error during init]
 * </pre>
 *
 * <p>Dich vu chet truoc khi co ket qua nen `getCredentialAsync` khong bao gio
 * goi callback: khong co bang chon tai khoan, khong co loi, nut Google bi
 * disable vinh vien. Loi cua OEM, nhung app phai chiu duoc.
 *
 * <h3>Vi sao duong nay tranh duoc loi do</h3>
 * <p>Google Sign-In cu noi thang voi Google Play Services
 * (`com.google.android.gms`) bang intent
 * `com.google.android.gms.auth.api.signin.ui.SignInActivity`, khong di qua
 * provider credential cua OEM. Tren may co GMS that thi day la duong on dinh
 * nhat.
 *
 * <h3>Dieu kien cau hinh</h3>
 * <p>Giong Credential Manager: can mot **OAuth client dang Android** trong
 * Google Cloud Console, khai bao dung `applicationId` ({@code com.doan.studyy})
 * va SHA-1 cua khoa ky APK. Thieu SHA-1 thi Google tra status 10
 * ({@code DEVELOPER_ERROR}) — {@link #describeStatus(int)} noi ro viec phai lam.
 */
public final class LegacyGoogleSignIn {

    /** Nguoi dung dong bang chon tai khoan. Khong phai loi. */
    public static final int STATUS_CANCELLED = 12501;

    /** Cau hinh OAuth trong Google Cloud Console chua dung (thuong la thieu SHA-1). */
    public static final int STATUS_DEVELOPER_ERROR = 10;

    /** May khong co Google Play Services, hoac qua cu. */
    public static final int STATUS_SERVICE_MISSING = 1;
    public static final int STATUS_SERVICE_VERSION_UPDATE_REQUIRED = 2;

    private LegacyGoogleSignIn() {
        throw new AssertionError("No instance for LegacyGoogleSignIn");
    }

    /**
     * Intent mo bang chon tai khoan Google.
     *
     * <p>`requestIdToken(Web Client ID)` de ID token tra ve co `aud` dung voi
     * cau hinh `app.google.client-id` cua backend. Dung Client ID dang
     * "Android" se bi server tu choi.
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
     * Doc ID token tu ket qua tra ve cua {@code SignInActivity}.
     *
     * <p>Goi tren main thread: {@code GoogleSignIn.getSignedInAccountFromIntent}
     * tra ve {@code Task}, va cac listener mac dinh chay tren main thread —
     * dung nhu moi callback Android khac.
     */
    @NonNull
    public static com.google.android.gms.tasks.Task<com.google.android.gms.auth.api.signin.GoogleSignInAccount>
    accountFrom(@NonNull Intent data) {
        return GoogleSignIn.getSignedInAccountFromIntent(data);
    }

    /**
     * Ma status cua {@link ApiException}.
     *
     * <p>Tra 0 khi ngoai le khong phai {@code ApiException} (loi khac: intent
     * hong, GMS tra ve du lieu la...).
     */
    public static int statusOf(@NonNull Exception error) {
        if (error instanceof ApiException) {
            return ((ApiException) error).getStatusCode();
        }
        return 0;
    }

    /**
     * Cau thong bao cho nguoi dung theo ma status.
     *
     * <p>Tach khoi Fragment de test duoc tren JVM — xem
     * {@code LegacyGoogleSignInTest}. Cau chu phai noi **viec phai lam**, khong
     * chi "da xay ra loi".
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

    /** True khi loi nay co the do cau hinh/GMS chu khong phai nguoi dung huy. */
    public static boolean isRecoverableByOtherProvider(int status) {
        return status != STATUS_CANCELLED;
    }
}
