package com.doan.studyy.core.network;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Khuan dang response chung cua backend: {@code {success, message, data}}.
 *
 * <p>Moi endpoint — thanh cong hay that bai — deu tra ve dung khuan nay,
 * nen app chi can mot lop de doc tat ca. Day chinh la kieu tra ve cua
 * {@link ApiService} (Retrofit + Gson doc thang {@code data} thanh model).
 *
 * <p>Luu y: {@link #isSuccess()} va HTTP status la hai thu khac nhau.
 * Backend co the tra HTTP 200 kem {@code success=false} (loi nghiep vu), va
 * loi 4xx cung co envelope day du de lay {@code message} hien thi cho nguoi
 * dung. Vi vay tang network kiem tra ca hai.
 *
 * @param <T> kieu du lieu cua {@code data}
 */
public final class ApiResponse<T> {

    @SerializedName("success")
    private boolean success;

    @SerializedName("message")
    @Nullable
    private String message;

    @SerializedName("data")
    @Nullable
    private T data;

    /** Gson can constructor rong. Khong dung truc tiep trong code app. */
    public ApiResponse() {
    }

    /** Dung trong test va khi can dung envelope bang tay. */
    public ApiResponse(boolean success, @Nullable String message, @Nullable T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public boolean isSuccess() {
        return success;
    }

    /** Cau tieng Viet backend gui kem; co the null neu response thieu field. */
    @Nullable
    public String getMessage() {
        return message;
    }

    @Nullable
    public T getData() {
        return data;
    }

    public boolean hasData() {
        return data != null;
    }

    /**
     * Lay du lieu, nem loi nghiep vu neu backend bao that bai. Dung khi
     * caller coi {@code data == null} la bat thuong.
     */
    public T requireData() throws ApiException {
        if (!success) {
            throw new ApiException(
                    // success=false tren HTTP 200 la loi nghiep vu.
                    ApiException.Kind.VALIDATION,
                    200,
                    message
            );
        }
        if (data == null) {
            throw new ApiException(
                    ApiException.Kind.PARSE,
                    200,
                    "Máy chủ không trả về dữ liệu mong đợi."
            );
        }
        return data;
    }

    @Override
    public String toString() {
        return "ApiResponse{success=" + success
                + ", message='" + message + '\''
                + ", data=" + data
                + '}';
    }
}
