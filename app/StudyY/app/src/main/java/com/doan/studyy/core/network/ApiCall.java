package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Đại diện cho một lời gọi API đã được cấu hình sẵn nhưng chưa thực thi.
 *
 * <p>Lớp này bọc lớp Call của thư viện Retrofit nhằm cung cấp 2 tính năng chính cho tầng ViewModel:
 * <ol>
 *   <li>Hàm execute(): Chạy đồng bộ (blocking) trên luồng nền và ném ra ApiException
 *    duy nhất cho mọi loại lỗi (mạng, HTTP, parse dữ liệu).</li>
 *   <li>Hàm cancel(): Hủy request mạng khi giao diện bị đóng.</li>
 * </ol>
 *
 * <p>Tại sao cần sử dụng Factory thay vì giữ trực tiếp một đối tượng Call?
 * Vì mỗi đối tượng Call của Retrofit chỉ có thể chạy một lần duy nhất. Khi gọi mạng gặp lỗi 401 
 * (hết hạn token), ApiClient cần tự động làm mới (refresh) token và gọi lại, đồng nghĩa với việc
 * nó phải tạo ra một lời gọi mạng hoàn toàn mới (clone) tới cùng endpoint đó.
 *
 * <p>Lớp này cung cấp các hook (callback) chạy sau khi request hoàn tất (thường dùng để lưu/xóa token):
 * <ul>
 *   <li>Hàm andThen(): Chỉ chạy callback này khi gọi API thành công.</li>
 *   <li>Hàm andThenAlways(): Luôn chạy callback này bất kể request thành công hay thất bại.</li>
 * </ul>
 *
 * <p>Lưu ý: Các exception sinh ra bên trong các hook này sẽ bị catch và bỏ qua (nuốt lỗi)
 * để tránh việc biến một request đã thực thi thành công trên server thành lỗi ở phía client.
 *
 * @param <T> Kiểu dữ liệu trả về khi gọi API thành công.
 */
public final class ApiCall<T> {

    /** Factory dùng để tạo một đối tượng Call mới cho cùng một endpoint. */
    public interface Factory<T> {
        @NonNull
        Call<ApiResponse<T>> newCall();
    }

    /** Callback chạy sau khi request thành công, nhận vào dữ liệu đã được bóc tách (có thể null). */
    public interface SuccessAction<T> {
        void run(
                @Nullable
                T value
        );
    }

    private final Factory<T> factory;
    private final String description;
    private final boolean requiresAuth;
    private final boolean expectsData;
    private final boolean local;
    @Nullable private final T localValue;
    private final List<SuccessAction<T>> successActions;
    private final List<Runnable> alwaysActions;

    private volatile Call<ApiResponse<T>> running;

    ApiCall(
            @NonNull Factory<T> factory,
            @NonNull String description,
            boolean requiresAuth,
            boolean expectsData
    ) {
        this(factory, description, requiresAuth, expectsData, false, null,
                new ArrayList<>(), new ArrayList<>());
    }

    private ApiCall(
            @NonNull Factory<T> factory,
            @NonNull String description,
            boolean requiresAuth,
            boolean expectsData,
            boolean local,
            @Nullable T localValue,
            @NonNull List<SuccessAction<T>> successActions,
            @NonNull List<Runnable> alwaysActions
    ) {
        this.factory = factory;
        this.description = description;
        this.requiresAuth = requiresAuth;
        this.expectsData = expectsData;
        this.local = local;
        this.localValue = localValue;
        this.successActions = successActions;
        this.alwaysActions = alwaysActions;
    }

    /**
     * Tạo một ApiCall trả về kết quả ngay lập tức mà không gửi request mạng nào.
     * Dùng cho các trường hợp không cần gọi Server (ví dụ: đăng xuất khi chưa từng đăng nhập).
     */
    @NonNull
    public static <T> ApiCall<T> completed(@Nullable T value) {
        return new ApiCall<>(
                () -> {
                    throw new IllegalStateException("ApiCall.completed không có request.");
                },
                "LOCAL",
                false,
                false,
                true,
                value,
                new ArrayList<>(),
                new ArrayList<>()
        );
    }

    /** Mô tả ngắn gọn endpoint, dùng để in log và debug ({@code toString()}). */
    @NonNull
    public String getDescription() {
        return description;
    }

    /** @return true nếu API này cần gửi kèm Access Token và được phép tự động refresh khi bị 401. */
    public boolean isAuthenticated() {
        return requiresAuth;
    }

    /** @return true nếu Server bắt buộc phải trả về {@code data} khác null khi thành công. */
    public boolean expectsData() {
        return expectsData;
    }

    /**
     * Đăng ký một hook chạy ngay sau khi request thành công.
     *
     * <p>Trả về chính instance hiện tại để hỗ trợ viết chuỗi (chaining).
     *
     * <p>Ví dụ: {@code api.login(body).andThen(session -> store.save(session))}
     */
    @NonNull
    public ApiCall<T> andThen(@NonNull SuccessAction<T> action) {
        successActions.add(action);
        return this;
    }

    /**
     * Đăng ký một hook luôn chạy sau khi request kết thúc (bất kể thành công hay thất bại).
     */
    @NonNull
    public ApiCall<T> andThenAlways(@NonNull Runnable action) {
        alwaysActions.add(action);
        return this;
    }

    /**
     * Thực thi lệnh gọi API một cách đồng bộ (blocking).
     * Yêu cầu: Bắt buộc phải gọi từ luồng nền (background thread), ví dụ như trong BaseViewModel.
     *
     * @return Dữ liệu bóc tách từ API (có thể null tùy API).
     * @throws ApiException Ném ra lỗi đã được chuẩn hóa cho mọi lỗi mạng, HTTP hoặc parse dữ liệu.
     */
    @Nullable
    public T execute() throws ApiException {
        try {
            T value = local ? localValue : ApiClient.get().execute(this);
            runSuccessActions(value);
            return value;
        } finally {
            runAlwaysActions();
        }
    }

    /** Tạo một request call mới cho endpoint này. Được dùng bởi ApiClient.execute(). */
    @NonNull
    Call<ApiResponse<T>> newCall() {
        return factory.newCall();
    }

    private void runSuccessActions(@Nullable T value) {
        for (SuccessAction<T> action : successActions) {
            try {
                action.run(value);
            } catch (RuntimeException ignored) {
                // Lỗi trong hook (ví dụ: lỗi ghi SharedPreferences) không được phép 
                // làm gián đoạn luồng chính hay biến một request thành công thành thất bại.
            }
        }
    }

    private void runAlwaysActions() {
        for (Runnable action : alwaysActions) {
            try {
                action.run();
            } catch (RuntimeException ignored) {
                // Tương tự, hook dọn dẹp lỗi không được phép làm hỏng kết quả trả về.
            }
        }
    }

    /** Hủy request đang chạy (nếu có). Hoàn toàn an toàn kể cả khi gọi hàm này nhiều lần. */
    public void cancel() {
        Call<ApiResponse<T>> call = running;
        if (call != null) {
            call.cancel();
        }
    }

    void attach(@NonNull Call<ApiResponse<T>> call) {
        this.running = call;
    }

    void detach() {
        this.running = null;
    }

    @NonNull
    @Override
    public String toString() {
        return "ApiCall{" + description
                + ", authenticated=" + requiresAuth
                + '}';
    }
}
