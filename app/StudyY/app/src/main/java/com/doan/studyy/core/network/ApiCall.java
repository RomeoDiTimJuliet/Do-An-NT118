package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

import retrofit2.Call;

/**
 * Mot loi goi API da cau hinh san nhung chua gui di.
 *
 * <p>Boc {@link Call} cua Retrofit de giu nguyen hai thu ma tang ViewModel can:
 * <ul>
 *   <li>{@link #execute()} chay blocking tren luong nen va nem dung mot
 *       {@link ApiException} cho moi loi (mang, HTTP, parse).</li>
 *   <li>{@link #cancel()} huy request khi man hinh dong.</li>
 * </ul>
 *
 * <p>Vi sao can {@link Factory} chu khong giu thang mot {@link Call}: moi
 * {@code retrofit2.Call} chi chay duoc **mot lan**. Khi gap 401, {@link ApiClient}
 * phai refresh token roi goi lai, tuc la can tao mot call moi tren cung mot
 * endpoint.
 *
 * <p>Hai hook chay sau khi request xong, dung de luu/xoa token:
 * <ul>
 *   <li>{@link #andThen(SuccessAction)} — chi khi thanh cong.</li>
 *   <li>{@link #andThenAlways(Runnable)} — ca khi thanh cong lan that bai.</li>
 * </ul>
 * Loi trong hook bi nuot de khong bien mot request da thanh cong thanh that bai.
 *
 * @param <T> kieu du lieu tra ve khi thanh cong
 */
public final class ApiCall<T> {

    /** Tao mot {@link Call} moi cho cung endpoint. */
    public interface Factory<T> {
        @NonNull
        Call<ApiResponse<T>> newCall();
    }

    /** Chay sau khi request thanh cong, voi du lieu da boc (co the null). */
    public interface SuccessAction<T> {
        void run(@Nullable T value);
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
     * Ket qua tra ve ngay, khong gui request nao. Dung khi khong con gi de goi
     * server (vi du dang xuat khi chua tung dang nhap).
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

    /** Mo ta ngan gon endpoint, dung cho log va {@code toString()}. */
    @NonNull
    public String getDescription() {
        return description;
    }

    /** True neu endpoint can access token va duoc phep refresh khi 401. */
    public boolean isAuthenticated() {
        return requiresAuth;
    }

    /** True neu server phai tra ve {@code data} khac null khi thanh cong. */
    public boolean expectsData() {
        return expectsData;
    }

    /**
     * Dang ky mot hook chay sau khi request thanh cong.
     *
     * <p>Tra ve chinh instance de noi chuoi:
     * {@code api.login(body).andThen(session -> store.save(session))}.
     */
    @NonNull
    public ApiCall<T> andThen(@NonNull SuccessAction<T> action) {
        successActions.add(action);
        return this;
    }

    /** Hook chay bat ke thanh cong hay that bai. */
    @NonNull
    public ApiCall<T> andThenAlways(@NonNull Runnable action) {
        alwaysActions.add(action);
        return this;
    }

    /**
     * Chay blocking. Nen goi tu luong nen (xem {@code BaseViewModel}).
     *
     * @throws ApiException moi loi mang, HTTP va parse deu duoc chuan hoa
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

    /** Tao mot call moi cho endpoint nay. Goi {@link ApiClient#execute(ApiCall)}. */
    @NonNull
    Call<ApiResponse<T>> newCall() {
        return factory.newCall();
    }

    private void runSuccessActions(@Nullable T value) {
        for (SuccessAction<T> action : successActions) {
            try {
                action.run(value);
            } catch (RuntimeException ignored) {
                // Loi trong hook (vi du SharedPreferences) khong duoc bien
                // mot request da thanh cong thanh that bai.
            }
        }
    }

    private void runAlwaysActions() {
        for (Runnable action : alwaysActions) {
            try {
                action.run();
            } catch (RuntimeException ignored) {
                // Tuong tu: hook don dep khong duoc lam hong ket qua.
            }
        }
    }

    /** Huy request dang chay, neu co. An toan khi goi nhieu lan. */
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
