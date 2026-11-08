package com.doan.studyy.core.utils;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiException;

/**
 * Kiem tra thiet bi co mang truoc khi goi API, de bao loi som va ro rang
 * thay vi de OkHttp nem {@code UnknownHostException}.
 *
 * <p>Can quyen {@code ACCESS_NETWORK_STATE} — da khai bao trong manifest.
 */
public final class NetworkUtils {

    private NetworkUtils() {
        throw new AssertionError("No instance for NetworkUtils");
    }

    /** True neu thiet bi dang co ket noi mang dung duoc. */
    public static boolean isConnected(@Nullable Context context) {
        if (context == null) {
            return false;
        }
        ConnectivityManager manager = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (manager == null) {
            // Khong lay duoc service thi khong the ket luan la mat mang;
            // de request tu thu va bao loi chinh xac hon.
            return true;
        }

        // minSdk = 24 nen luon co API Network-capability.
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
     * Nem {@link ApiException} loai {@code NETWORK} ngay neu mat mang.
     * Dung o dau moi request de UI bao loi tuc thi.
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

    /** Mo ta loai ket noi hien tai, dung cho log chan doan. */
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
