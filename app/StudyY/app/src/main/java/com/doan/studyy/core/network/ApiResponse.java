package com.doan.studyy.core.network;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

/**
 * Khuôn dạng (Envelope) Response chung mà Backend trả về: {success, message, data}.
 *
 * <p>Mọi endpoint từ Backend (bất kể thành công hay thất bại) đều được thiết kế trả về
 * đúng chuẩn JSON này. Nhờ vậy, App chỉ cần tạo đúng một class này để đón toàn bộ dữ liệu.
 * Trong thư viện Retrofit + Gson, lớp này sẽ giúp tự động bóc tách phần {@code data} thành các Model (ví dụ: User, Session...).
 *
 * <p>Lưu ý quan trọng:
 * Biến {@code success} bên trong JSON và Mã trạng thái HTTP (HTTP status) là hai thứ HOÀN TOÀN ĐỘC LẬP.
 * Backend có thể trả về HTTP 200 OK nhưng {@code success = false} (gọi là Lỗi Nghiệp Vụ - Business Error).
 * Ngược lại, những lỗi như HTTP 400 Bad Request cũng sẽ đi kèm vỏ bọc chuẩn này để App đọc được {@code message}
 * và hiển thị lỗi tiếng Việt thân thiện lên màn hình.
 * Đó là lý do tại sao ở tầng Network (file ApiClient) phải kiểm tra thủ công cả 2 cờ này.
 *
 * @param <T> Kiểu dữ liệu thật sự nằm trong trường {@code data}.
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

    /** Bắt buộc phải có constructor rỗng cho GSON sử dụng để parse dữ liệu. Không dùng thủ công trong App. */
    public ApiResponse() {
    }

    /** Dùng để tạo Mock Response phục vụ cho việc viết Unit Test. */
    public ApiResponse(boolean success, @Nullable String message, @Nullable T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    public boolean isSuccess() {
        return success;
    }

    /** Trả về chuỗi thông báo tiếng Việt từ Backend. Có thể rỗng nếu Backend không thèm gửi. */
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
     * Bóc tách và lấy dữ liệu lõi ra. 
     * Nếu Server báo lỗi (success = false), nó sẽ chủ động ném ra ngoại lệ Nghiệp vụ (Validation Error).
     * Hàm này thường dùng khi đoạn code gọi API mặc định rằng "nếu không có dữ liệu trả về thì chứng tỏ có lỗi".
     */
    public T requireData() throws ApiException {
        if (!success) {
            throw new ApiException(
                    // Lỗi Nghiệp Vụ (Business Logic) khi HTTP 200 nhưng success = false.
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