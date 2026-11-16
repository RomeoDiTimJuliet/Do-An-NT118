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
 * Lop cha cua moi ViewModel.
 *
 * <p>Cung cap:
 * <ul>
 *   <li>{@link #loading} va {@link #error} de Fragment chi can observe.</li>
 *   <li>{@link #execute(ApiCall, MutableLiveData)} chay request tren luong nen,
 *       tu day ket qua ve main thread, va tu huy khi man hinh dong.</li>
 * </ul>
 *
 * <p>Su dung:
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
 * <p>{@code execute} tu set {@link Resource#loading()} truoc khi chay, nen
 * Fragment khong phai tu bat/tat ProgressBar theo cach thu cong.
 */
public abstract class BaseViewModel extends ViewModel {

    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(runnable -> {
        Thread thread = new Thread(runnable, "studyy-network");
        thread.setDaemon(true);
        return thread;
    });

    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    /** True trong luc co it nhat mot request dang chay. */
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);

    /** Loi gan nhat; Fragment observe de hien Snackbar/Dialog. */
    private final MutableLiveData<ApiException> error = new MutableLiveData<>();

    /** Cac request dang bay, de huy trong {@link #onCleared()}. */
    private final List<ApiCall<?>> inFlight = new ArrayList<>();

    /** Request moi nhat cua tung target; chi truy cap tren main thread. */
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

    /** Xoa loi da hien de khong hien lai khi Fragment duoc tao lai. */
    public void clearError() {
        error.setValue(null);
    }

    /**
     * Chay {@code call} tren luong nen va day ket qua vao {@code target}.
     *
     * @param call   endpoint can goi
     * @param target noi nhan ket qua, thuong la mot {@code MutableLiveData<Resource<T>>}
     * @param <T>    kieu du lieu thanh cong
     */
    protected <T> void execute(@NonNull ApiCall<T> call, @NonNull MutableLiveData<Resource<T>> target) {
        synchronized (inFlight) {
            inFlight.add(call);
        }
        // Chi request goi sau cung cho moi target duoc ghi ket qua; phan hoi cu toi
        // muon (bam nhanh doi ngay, go tim kiem) khong duoc de len phan hoi moi.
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
                // Khong de mot loi bat ngo lam chet luong nen va treo UI o LOADING.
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
     * Chay request ma khong can {@code Resource}: dung cho thao tac phu
     * (vi du logout, goi ngam). Ket qua chi bao qua {@link #getError()}.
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
     * Ghi lai loi request o ban debug.
     *
     * <p>Chi chay khi {@link BuildConfig#DEBUG}: ban release khong ghi gi, nen
     * khong lo thong tin request ra logcat tren may nguoi dung. Muc dich la
     * doc duoc HTTP status that khi UI chi hien mot cau tieng Viet chung chung.
     */
    private static void logFailure(@NonNull ApiCall<?> call, @NonNull ApiException e) {
        if (!BuildConfig.DEBUG) {
            return;
        }
        Log.w("StudyYNet", call.getDescription()
                + " -> " + e.getKind() + " HTTP " + e.getHttpStatus()
                + " : " + e.getUserMessage(), e);
    }

    /** Dang co request chay hay khong (doc dong bo, dung trong test). */
    public boolean hasPendingRequests() {
        synchronized (inFlight) {
            return !inFlight.isEmpty();
        }
    }

    /**
     * Huy moi request khi ViewModel bi huy (man hinh dong, xoay man hinh...).
     * Nho vay khong con callback ve mot Fragment da chet.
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
