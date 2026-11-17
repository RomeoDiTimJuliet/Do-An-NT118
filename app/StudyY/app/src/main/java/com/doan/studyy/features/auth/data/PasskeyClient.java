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
 * Boc Credential Manager cho ma khoa (passkey): lay chu ky dang nhap va tao ma
 * khoa moi.
 *
 * <p>Day la lop duy nhat cua tinh nang ma khoa cham vao Credential Manager.
 * Options la chuoi JSON do server cap (da bo lop {@code publicKey}); ket qua la
 * chuoi JSON gui nguyen len server, app khong parse.
 *
 * <p>Phai truyen **Activity** lam context: bang chon ma khoa cua he dieu hanh
 * can mot cua so de hien len. Callback luon chay tren main thread va chi goi
 * mot lan.
 *
 * <p>Ma khoa chi dung duoc khi domain trong {@code rpId} cong khai file
 * {@code /.well-known/assetlinks.json} khop voi package va chu ky cua app (xem
 * docs/passkeys-assetlinks.json).
 */
public final class PasskeyClient {

    /** Ket qua tra ve cho Fragment. */
    public interface Callback {

        /** Chuoi JSON ket qua cua Credential Manager, gui nguyen len server. */
        void onSuccess(@NonNull String responseJson);

        /** Nguoi dung dong bang chon. Khong phai loi, khong hien thong bao do. */
        void onCancelled();

        /** May chua co ma khoa nao cho ung dung nay (chi xay ra khi dang nhap). */
        void onNoCredential();

        /** Loi that: hien cho nguoi dung. */
        void onError(@NonNull String message);
    }

    private final Context context;

    public PasskeyClient(@NonNull Context context) {
        this.context = context;
    }

    /** Dang nhap: hien bang chon ma khoa va ky challenge cua server. */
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
            // options khong hop le hoac may khong ho tro Credential Manager
            callback.onError("Thiết bị không hỗ trợ đăng nhập bằng mã khóa.");
        }
    }

    /** Tao ma khoa moi tren thiet bi theo options cua server. */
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
