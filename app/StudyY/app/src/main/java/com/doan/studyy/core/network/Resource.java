package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Bọc dữ liệu từ ViewModel ra UI theo đúng 3 trạng thái.
 *
 * <p>UI chỉ cần {@code switch (resource.getStatus())} là biết phải vẽ gì:
 * hiện vòng xoay, vẽ dữ liệu hay hiện thông báo lỗi.
 *
 * @param <T> kiểu dữ liệu khi thành công
 */
public final class Resource<T> {

    public enum Status {
        /** Đang chờ phản hồi. */
        LOADING,
        /** Có dữ liệu. {@link #getData()} khác null. */
        SUCCESS,
        /** Thất bại. {@link #getError()} khác null. */
        ERROR
    }

    private static final Resource<?> LOADING = new Resource<>(Status.LOADING, null, null);

    private final Status status;
    private final T data;
    private final ApiException error;

    private Resource(Status status, @Nullable T data, @Nullable ApiException error) {
        this.status = status;
        this.data = data;
        this.error = error;
    }

    /** Trạng thái đang tải, dùng chung một instance vì không mang dữ liệu. */
    @SuppressWarnings("unchecked")
    public static <T> Resource<T> loading() {
        return (Resource<T>) LOADING;
    }

    /**
     * Thành công. {@code data} có thể null với các endpoint không trả dữ liệu
     * ({@code /auth/logout}, {@code /auth/password/*}, {@code DELETE /users/me});
     * khi đó nên dùng {@code Resource<Void>} để người đọc thấy rõ ý định.
     */
    public static <T> Resource<T> success(@Nullable T data) {
        return new Resource<>(Status.SUCCESS, data, null);
    }

    public static <T> Resource<T> error(@NonNull ApiException error) {
        return new Resource<>(Status.ERROR, null, error);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isLoading() {
        return status == Status.LOADING;
    }

    public boolean isSuccess() {
        return status == Status.SUCCESS;
    }

    public boolean isError() {
        return status == Status.ERROR;
    }

    /** Chỉ khác null khi {@link #isSuccess()}. */
    @Nullable
    public T getData() {
        return data;
    }

    /** Chỉ khác null khi {@link #isError()}. */
    @Nullable
    public ApiException getError() {
        return error;
    }

    /**
     * Câu thông báo hiện trên UI: lỗi cụ thể nếu thất bại, ngược lại null.
     * Giúp Fragment không phải null-check hai lần.
     */
    @Nullable
    public String getErrorMessage() {
        return error == null ? null : error.getUserMessage();
    }

    @Override
    public String toString() {
        return "Resource{" + status + ", data=" + data + ", error=" + error + '}';
    }
}
