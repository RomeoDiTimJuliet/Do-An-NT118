package com.doan.studyy.core.network;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Mot loi goi API da cau hinh san nhung chua gui di.
 *
 * <p>Moi endpoint trong {@link ApiService} tra ve mot {@code ApiCall<T>}.
 * {@link ApiClient#execute(ApiCall)} chay blocking tren luong nen;
 * {@link #cancel()} huy request khi nguoi dung roi man hinh
 * ({@code BaseViewModel.onCleared()}).
 *
 * <p>Ngoai phuong thuc HTTP va duong dan, {@code ApiCall} con mang co
 * {@link #isAuthenticated()}: endpoint can token se duoc gan header
 * {@code Authorization} va duoc phep refresh khi gap 401. Endpoint cong khai
 * (dang ky, quen mat khau) thi khong.
 *
 * <p>Hai hook chay sau khi request xong, dung de luu/xoa token:
 * <ul>
 *   <li>{@link #andThen(SuccessAction)} — chi khi thanh cong (du lieu da parse).</li>
 *   <li>{@link #andThenAlways(Runnable)} — ca khi thanh cong lan that bai.</li>
 * </ul>
 * Hook khong duoc nem exception ra ngoai; loi trong hook bi nuot de khong
 * bien mot request thanh cong thanh that bai.
 *
 * @param <T> kieu du lieu tra ve khi thanh cong
 */
public final class ApiCall<T> {

    /** Doc {@code data} cua envelope thanh model. */
    public interface Parser<T> {
        @NonNull
        T parse(@NonNull JSONObject data) throws JSONException;
    }

    /** Chay sau khi request thanh cong, voi du lieu da parse (co the null). */
    public interface SuccessAction<T> {
        void run(@Nullable T value);
    }

    private final String method;
    private final String path;
    @Nullable private final JSONObject body;
    @Nullable private final Parser<T> parser;
    private final boolean authenticated;
    private final boolean local;
    @Nullable private final T localValue;
    private final List<SuccessAction<T>> successActions;
    private final List<Runnable> alwaysActions;

    private volatile okhttp3.Call running;

    ApiCall(
            @NonNull String method,
            @NonNull String path,
            @Nullable JSONObject body,
            @Nullable Parser<T> parser,
            boolean authenticated
    ) {
        this(method, path, body, parser, authenticated, false, null,
                new ArrayList<>(), new ArrayList<>());
    }

    private ApiCall(
            @NonNull String method,
            @NonNull String path,
            @Nullable JSONObject body,
            @Nullable Parser<T> parser,
            boolean authenticated,
            boolean local,
            @Nullable T localValue,
            @NonNull List<SuccessAction<T>> successActions,
            @NonNull List<Runnable> alwaysActions
    ) {
        this.method = method;
        this.path = path;
        this.body = body;
        this.parser = parser;
        this.authenticated = authenticated;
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
        return new ApiCall<>("LOCAL", "", null, null, false, true, value,
                new ArrayList<>(), new ArrayList<>());
    }

    @NonNull
    public String getMethod() {
        return method;
    }

    @NonNull
    public String getPath() {
        return path;
    }

    /** Body JSON, hoac null voi GET va DELETE khong body. */
    @Nullable
    JSONObject getBody() {
        return body;
    }

    @Nullable
    Parser<T> getParser() {
        return parser;
    }

    /** True neu endpoint can access token va duoc phep refresh khi 401. */
    public boolean isAuthenticated() {
        return authenticated;
    }

    /** True neu khong gui request ma tra ve {@link #getLocalValue()} ngay. */
    boolean isLocal() {
        return local;
    }

    @Nullable
    T getLocalValue() {
        return localValue;
    }

    /**
     * Dang ky mot hook chay sau khi request thanh cong.
     *
     * <p>Tra ve chinh instance de noi chuoi:
     * {@code api.login(...).andThen(session -> store.save(session))}.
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
        okhttp3.Call call = running;
        if (call != null) {
            call.cancel();
        }
    }

    void attach(@NonNull okhttp3.Call call) {
        this.running = call;
    }

    void detach() {
        this.running = null;
    }

    @NonNull
    @Override
    public String toString() {
        return "ApiCall{" + method + ' ' + path
                + ", authenticated=" + authenticated
                + '}';
    }
}
