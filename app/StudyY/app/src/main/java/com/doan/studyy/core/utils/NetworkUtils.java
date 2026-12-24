package com.doan.studyy.core.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiException;

/**
 * Kiểm tra thiết bị có mạng trước khi gọi API, để báo lỗi sớm và rõ ràng
 * thay vì để OkHttp ném {@code UnknownHostException}.
 *
 * <p>Cần quyền {@code ACCESS_NETWORK_STATE} — đã khai báo trong manifest.
 */
public final class NetworkUtils {

    private NetworkUtils() {
        throw new AssertionError("No instance for NetworkUtils");
    }

    /** True nếu thiết bị đang có kết nối mạng dùng được. */
    public static boolean isConnected(@Nullable Context context) {
        if (context == null) {
            return false;
        }
        ConnectivityManager manager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            // Không lấy được service thì không thể kết luận là mất mạng;
            // để request tự thử và báo lỗi chính xác hơn.
            return true;
        }

        // minSdk = 24 nên luôn có API Network-capability.
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return false;
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        return capabilities != null
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }

    /**
     * Ném {@link ApiException} loại {@code NETWORK} ngay nếu mất mạng.
     * Dùng ở đầu mỗi request để UI báo lỗi tức thì.
     */
    public static void requireConnection(@Nullable Context context) throws ApiException {
        if (!isConnected(context)) {
            throw new ApiException(
                    ApiException.Kind.NETWORK,
                    0,
                    "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi hoặc dữ liệu di động."
            );
        }
    }

    /** Mô tả loại kết nối hiện tại, dùng cho log chẩn đoán. */
    @NonNull
    public static String describe(@Nullable Context context) {
        if (context == null) {
            return "unknown";
        }
        ConnectivityManager manager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            return "unknown";
        }
        Network network = manager.getActiveNetwork();
        if (network == null) {
            return "none";
        }
        NetworkCapabilities capabilities = manager.getNetworkCapabilities(network);
        if (capabilities == null) {
            return "none";
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
            return "wifi";
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
            return "cellular";
        }
        if (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
            return "ethernet";
        }
        return "other";
    }
}
