package com.doan.studyy.features.auth.data;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.CreateCredentialResponse;
import androidx.credentials.CreatePublicKeyCredentialRequest;
import androidx.credentials.CreatePublicKeyCredentialResponse;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.GetPublicKeyCredentialOption;
import androidx.credentials.PublicKeyCredential;
import androidx.credentials.exceptions.CreateCredentialCancellationException;
import androidx.credentials.exceptions.CreateCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

/**
 * Bọc Credential Manager cho mã khóa (passkey): lấy chữ ký đăng nhập và tạo mã
 * khóa mới.
 *
 * <p>Đây là lớp duy nhất của tính năng mã khóa chạm vào Credential Manager.
 * Options là chuỗi JSON do server cấp (đã bỏ lớp {@code publicKey}); kết quả là
 * chuỗi JSON gửi nguyên lên server, app không parse.
 *
 * <p>Phải truyền <strong>Activity</strong> làm context: bảng chọn mã khóa của hệ điều hành
 * cần một cửa sổ để hiện lên. Callback luôn chạy trên main thread và chỉ gọi
 * một lần.
 *
 * <p>Mã khóa chỉ dùng được khi domain trong {@code rpId} công khai file
 * {@code /.well-known/assetlinks.json} khớp với package và chữ ký của app (xem
 * docs/passkeys-assetlinks.json).
 */
public final class PasskeyClient {

    /** Kết quả trả về cho Fragment. */
    public interface Callback {

        /** Chuỗi JSON kết quả của Credential Manager, gửi nguyên lên server. */
        void onSuccess(@NonNull String responseJson);

        /** Người dùng đóng bảng chọn. Không phải lỗi, không hiện thông báo đỏ. */
        void onCancelled();

        /** Máy chưa có mã khóa nào cho ứng dụng này (chỉ xảy ra khi đăng nhập). */
        void onNoCredential();

        /** Lỗi thật: hiện cho người dùng. */
        void onError(@NonNull String message);
    }

    private final Context context;

    public PasskeyClient(@NonNull Context context) {
        this.context = context;
    }

    /** Đăng nhập: hiện bảng chọn mã khóa và ký challenge của server. */
    public void get(@NonNull String requestJson, @NonNull Callback callback) {

        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(new GetPublicKeyCredentialOption(requestJson))
                .build();

        try {
            CredentialManager.create(context).getCredentialAsync(
                    context,
                    request,
                    null,
                    ContextCompat.getMainExecutor(context),
                    new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {

                        @Override
                        public void onResult(@NonNull GetCredentialResponse result) {
                            if (result.getCredential() instanceof PublicKeyCredential) {
                                callback.onSuccess(
                                        ((PublicKeyCredential) result.getCredential())
                                                .getAuthenticationResponseJson());
                            } else {
                                callback.onError("Không nhận dạng được mã khóa trả về.");
                            }
                        }

                        @Override
                        public void onError(@NonNull GetCredentialException e) {
                            if (e instanceof GetCredentialCancellationException) {
                                callback.onCancelled();
                            } else if (e instanceof NoCredentialException) {
                                callback.onNoCredential();
                            } else {
                                callback.onError("Đăng nhập bằng mã khóa thất bại. Vui lòng thử lại.");
                            }
                        }
                    }
            );
        } catch (RuntimeException e) {
            // options không hợp lệ hoặc máy không hỗ trợ Credential Manager
            callback.onError("Thiết bị không hỗ trợ đăng nhập bằng mã khóa.");
        }
    }

    /** Tạo mã khóa mới trên thiết bị theo options của server. */
    public void create(@NonNull String requestJson, @NonNull Callback callback) {

        try {
            CredentialManager.create(context).createCredentialAsync(
                    context,
                    new CreatePublicKeyCredentialRequest(requestJson),
                    null,
                    ContextCompat.getMainExecutor(context),
                    new CredentialManagerCallback<CreateCredentialResponse, CreateCredentialException>() {

                        @Override
                        public void onResult(@NonNull CreateCredentialResponse result) {
                            if (result instanceof CreatePublicKeyCredentialResponse) {
                                callback.onSuccess(
                                        ((CreatePublicKeyCredentialResponse) result)
                                                .getRegistrationResponseJson());
                            } else {
                                callback.onError("Không nhận dạng được mã khóa vừa tạo.");
                            }
                        }

                        @Override
                        public void onError(@NonNull CreateCredentialException e) {
                            if (e instanceof CreateCredentialCancellationException) {
                                callback.onCancelled();
                            } else {
                                callback.onError("Không tạo được mã khóa. Vui lòng thử lại.");
                            }
                        }
                    }
            );
        } catch (RuntimeException e) {
            callback.onError("Thiết bị không hỗ trợ mã khóa.");
        }
    }
}
