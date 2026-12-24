package com.doan.studyy.core.base;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.doan.studyy.BuildConfig;
import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiException;
import com.doan.studyy.core.network.Resource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lớp cha của mọi ViewModel.
 *
 * <p>Cung cấp:
 * <ul>
 *   <li>{@link #loading} và {@link #error} để Fragment chỉ cần observe.</li>
 *   <li>{@link #execute(ApiCall, MutableLiveData)} chạy request trên luồng nền,
 *       tự đẩy kết quả về main thread, và tự hủy khi màn hình đóng.</li>
 * </ul>
 *
 * <p>Sử dụng:
 * <pre>
 * public final class AuthViewModel extends BaseViewModel {
 *     public final MutableLiveData&lt;Resource&lt;AuthSession&gt;&gt; loginState = new MutableLiveData&lt;&gt;();
 *
 *     public void login(String phone, String password) {
 *         execute(ApiService.get().login(phone, password), loginState);
 *     }
 * }
 * </pre>
 *
 * <p>{@code execute} tự set {@link Resource#loading()} trước khi chạy, nên
 * Fragment không phải tự bật/tắt ProgressBar theo cách thủ công.
 */
public abstract class BaseViewModel extends ViewModel {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "studyy-network");
        thread.setDaemon(true);
        return thread;
    });

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    /** True trong lúc có ít nhất một request đang chạy. */
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    /** Lỗi gần nhất; Fragment observe để hiện Snackbar/Dialog. */
    private final MutableLiveData<ApiException> error = new MutableLiveData<>();

    /** Các request đang bay, để hủy trong {@link #onCleared()}. */
    private final List<ApiCall<?>> inFlight = new ArrayList<>();

    /** Request mới nhất của từng target; chỉ truy cập trên main thread. */
    private final java.util.IdentityHashMap<MutableLiveData<?>, ApiCall<?>> latest =
            new java.util.IdentityHashMap<>();

    protected BaseViewModel() {
    }

    @NonNull
    public LiveData<Boolean> getLoading() {
        return loading;
    }

    @NonNull
    public LiveData<ApiException> getError() {
        return error;
    }

    /** Xóa lỗi đã hiện để không hiện lại khi Fragment được tạo lại. */
    public void clearError() {
        error.setValue(null);
    }

    /**
     * Chạy {@code call} trên luồng nền và đẩy kết quả vào {@code target}.
     *
     * @param call   endpoint cần gọi
     * @param target nơi nhận kết quả, thường là một {@code MutableLiveData<Resource<T>>}
     * @param <T>    kiểu dữ liệu thành công
     */
    protected <T> void execute(@NonNull ApiCall<T> call, @NonNull MutableLiveData<Resource<T>> target) {
        synchronized (inFlight) {
            inFlight.add(call);
        }
        // Chỉ request gọi sau cùng cho mỗi target được ghi kết quả; phản hồi cũ tới
        // muộn (bấm nhanh đổi ngày, gõ tìm kiếm) không được đè lên phản hồi mới.
        latest.put(target, call);
        target.setValue(Resource.loading());
        loading.setValue(true);

        EXECUTOR.execute(() -> {
            Resource<T> result;
            try {
                T data = call.execute();
                result = Resource.success(data);
            } catch (ApiException e) {
                logFailure(call, e);
                result = Resource.error(e);
            } catch (RuntimeException e) {
                // Không để một lỗi bất ngờ làm chết luồng nền và treo UI ở LOADING.
                result = Resource.error(new ApiException(
                        ApiException.Kind.UNKNOWN,
                        0,
                        "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.",
                        e
                ));
            } finally {
                synchronized (inFlight) {
                    inFlight.remove(call);
                }
            }

            final Resource<T> delivered = result;
            MAIN_HANDLER.post(() -> {
                if (latest.get(target) == call) {
                    latest.remove(target);
                    target.setValue(delivered);
                    if (delivered.isError() && delivered.getError() != null) {
                        error.setValue(delivered.getError());
                    }
                }
                synchronized (inFlight) {
                    loading.setValue(!inFlight.isEmpty());
                }
            });
        });
    }

    /**
     * Chạy request mà không cần {@code Resource}: dùng cho thao tác phụ
     * (ví dụ logout, gọi ngầm). Kết quả chỉ báo qua {@link #getError()}.
     */
    protected <T> void executeQuietly(@NonNull ApiCall<T> call) {
        synchronized (inFlight) {
            inFlight.add(call);
        }
        loading.setValue(true);

        EXECUTOR.execute(() -> {
            ApiException failure = null;
            try {
                call.execute();
            } catch (ApiException e) {
                logFailure(call, e);
                failure = e;
            } catch (RuntimeException e) {
                failure = new ApiException(
                        ApiException.Kind.UNKNOWN,
                        0,
                        "Đã xảy ra lỗi không mong đợi. Vui lòng thử lại.",
                        e
                );
            } finally {
                synchronized (inFlight) {
                    inFlight.remove(call);
                }
            }
            final ApiException deliveredFailure = failure;
            MAIN_HANDLER.post(() -> {
                if (deliveredFailure != null) {
                    error.setValue(deliveredFailure);
                }
                synchronized (inFlight) {
                    loading.setValue(!inFlight.isEmpty());
                }
            });
        });
    }

    /**
     * Ghi lại lỗi request ở bản debug.
     *
     * <p>Chỉ chạy khi {@link BuildConfig#DEBUG}: bản release không ghi gì, nên
     * không lộ thông tin request ra logcat trên máy người dùng. Mục đích là
     * đọc được HTTP status thật khi UI chỉ hiện một câu tiếng Việt chung chung.
     */
    private static void logFailure(@NonNull ApiCall<?> call, @NonNull ApiException e) {
        if (!BuildConfig.DEBUG) {
            return;
        }
        Log.w("StudyYNet", call.getDescription()
                + " -> " + e.getKind() + " HTTP " + e.getHttpStatus()
                + " : " + e.getUserMessage(), e);
    }

    /** Đang có request chạy hay không (đọc đồng bộ, dùng trong test). */
    public boolean hasPendingRequests() {
        synchronized (inFlight) {
            return !inFlight.isEmpty();
        }
    }

    /**
     * Hủy mọi request khi ViewModel bị hủy (màn hình đóng, xoay màn hình...).
     * Nhờ vậy không còn callback về một Fragment đã chết.
     */
    @Override
    protected void onCleared() {
        List<ApiCall<?>> pending;
        synchronized (inFlight) {
            pending = new ArrayList<>(inFlight);
            inFlight.clear();
        }
        for (ApiCall<?> call : pending) {
            call.cancel();
        }
        loading.setValue(false);
    }
}
