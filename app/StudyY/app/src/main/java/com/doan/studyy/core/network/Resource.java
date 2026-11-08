package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Boc du lieu tu ViewModel ra UI theo dung 3 trang thai.
 *
 * <p>UI chi can {@code switch (resource.getStatus())} la biet phai ve gi:
 * hien vong xoay, ve du lieu hay hien thong bao loi.
 *
 * @param <T> kieu du lieu khi thanh cong
 */
public final class Resource<T> {

    public enum Status {
        /** Dang cho phan hoi. */
        LOADING,
        /** Co du lieu. {@link #getData()} khac null. */
        SUCCESS,
        /** That bai. {@link #getError()} khac null. */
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

    /** Trang thai dang tai, dung chung mot instance vi khong mang du lieu. */
    @SuppressWarnings("unchecked")
    public static <T> Resource<T> loading() {
        return (Resource<T>) LOADING;
    }

    /**
     * Thanh cong. {@code data} co the null voi cac endpoint khong tra du lieu
     * ({@code /auth/logout}, {@code /auth/password/*}, {@code DELETE /users/me});
     * khi do nen dung {@code Resource<Void>} de nguoi doc thay ro y dinh.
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

    /** Chi khac null khi {@link #isSuccess()}. */
    @Nullable
    public T getData() {
        return data;
    }

    /** Chi khac null khi {@link #isError()}. */
    @Nullable
    public ApiException getError() {
        return error;
    }

    /**
     * Cau thong bao hien tren UI: loi cu the neu that bai, nguoc lai null.
     * Giup Fragment khong phai null-check hai lan.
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
