package com.doan.studyy.features.auth.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.doan.studyy.core.utils.Constants;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Lay Google ID token bang Credential Manager (Android 4.4+, khong can
 * {@code GoogleSignInClient} cu).
 *
 * <p>ID token tra ve co {@code aud} = Web Client ID. Backend kiem tra chu ky
 * bang JWKS cua Google va so {@code aud} voi cau hinh
 * {@code app.google.client-id}, nen **bat buoc** truyen dung Web Client ID —
 * dung Client ID dang "Android" se bi tu choi.
 *
 * <p>Day la lop duy nhat cham vao Credential Manager. Ket qua tra ve qua
 * {@link Callback} tren main thread, giong moi callback Android khac.
 */
public final class GoogleSignInClient {

    private static final String TAG = "GoogleSignIn";

    /** Ket qua tra ve cho Fragment. */
    public interface Callback {

        /** Co ID token de doi sang phien StudyY. */
        void onToken(@NonNull String idToken);

        /**
         * Nguoi dung dong bang chon tai khoan. Khong phai loi — khong hien
         * thong bao do.
         */
        void onCancelled();

        /** Loi that: chua cau hinh, may khong co Google Play Services, ... */
        void onError(@NonNull String message);
    }

    private static final Executor CALLBACK_EXECUTOR = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "studyy-google-signin");
        thread.setDaemon(true);
        return thread;
    });

    private final Context appContext;

    public GoogleSignInClient(@NonNull Context context) {
        this.appContext = context.getApplicationContext();
    }

    /** True khi da build kem Web Client ID. */
    public static boolean isConfigured() {
        return Constants.GOOGLE_WEB_CLIENT_ID != null
                && !Constants.GOOGLE_WEB_CLIENT_ID.trim().isEmpty();
    }

    /**
     * Mo bang chon tai khoan Google.
     *
     * <p>Goi tu main thread. Callback duoc goi dung mot lan, tren main thread.
     */
    public void requestIdToken(@NonNull Callback callback) {

        if (!isConfigured()) {
            callback.onError(
                    "Đăng nhập Google chưa được cấu hình trong bản build này.");
            return;
        }

        CredentialManager manager = CredentialManager.create(appContext);

        GetGoogleIdOption option = new GetGoogleIdOption.Builder()
                // false = cho phep hien moi tai khoan tren may, khong chi tai
                // khoan da tung dung app nay. Bat true se an cac tai khoan
                // khac va nguoi dung tuong app bi loi.
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(Constants.GOOGLE_WEB_CLIENT_ID)
                // Nhan dien tai khoan da cap quyen truoc do de dang nhap lai
                // bang mot cham, khong hien bang chon lan nua.
                .setAutoSelectEnabled(false)
                .build();

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();

        manager.getCredentialAsync(
                appContext,
                request,
                null,
                CALLBACK_EXECUTOR,
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {

                    @Override
                    public void onResult(GetCredentialResponse result) {
                        handleResult(result, callback);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        handleError(e, callback);
                    }
                }
        );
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
            // createFrom nem IllegalArgumentException khi payload khong dung
            // dinh dang. Log lai de con dau vet khi debug.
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
            // May chua dang nhap Google nao, hoac khong co Google Play
            // Services. Thong bao khac han loi mang de nguoi dung biet phai
            // lam gi.
            callback.onError(
                    "Không tìm thấy tài khoản Google trên máy. "
                            + "Hãy thêm tài khoản Google trong Cài đặt → Tài khoản.");
            return;
        }

        Log.w(TAG, "Credential Manager loi: " + e.getType(), e);
        callback.onError("Đăng nhập Google thất bại. Vui lòng thử lại.");
    }
}