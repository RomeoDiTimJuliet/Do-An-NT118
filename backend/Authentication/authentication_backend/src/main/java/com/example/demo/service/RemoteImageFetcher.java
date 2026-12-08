package com.example.demo.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Tai anh tu URL cho webadmin. Server la ben goi nen day la diem SSRF: chi http/https, moi dia
 * chi ma ten mien phan giai ra (ke ca sau moi lan chuyen huong) phai la dia chi cong cong, gioi han
 * dung luong va thoi gian.
 */
@Component
public class RemoteImageFetcher {

    static final int MAX_BYTES = 10 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 4;
    private static final int BODY_DEADLINE_SECONDS = 20;

    private final boolean allowPrivateHosts;
    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    /** {@code allow-private-hosts} chi bat trong profile test (may chu thu nam tren 127.0.0.1). */
    public RemoteImageFetcher(@Value("${app.admin.image.allow-private-hosts:false}") boolean allowPrivateHosts) {
        this.allowPrivateHosts = allowPrivateHosts;
    }

    /** Byte anh goc (chua xu ly). Nem {@link IllegalArgumentException} voi thong diep tieng Viet. */
    public byte[] fetch(String url) {
        URI uri = parse(url);
        for (int hop = 0; hop <= MAX_REDIRECTS; hop++) {
            checkHost(uri);
            HttpResponse<InputStream> response;
            try {
                response = client.send(HttpRequest.newBuilder(uri)
                                .timeout(Duration.ofSeconds(15))
                                .header("User-Agent", "StudyY-Admin/1.0")
                                .header("Accept", "image/*,*/*;q=0.5")
                                .GET().build(),
                        HttpResponse.BodyHandlers.ofInputStream());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalArgumentException("Bị gián đoạn khi tải ảnh");
            } catch (IOException | RuntimeException e) {
                throw new IllegalArgumentException("Không tải được ảnh từ " + shorten(url));
            }

            int status = response.statusCode();
            if (status >= 300 && status < 400) {
                closeQuietly(response.body());
                String location = response.headers().firstValue("Location").orElse(null);
                if (location == null || hop == MAX_REDIRECTS) {
                    throw new IllegalArgumentException("Liên kết ảnh chuyển hướng quá nhiều lần");
                }
                uri = parse(uri.resolve(location).toString());
                continue;
            }
            if (status != 200) {
                closeQuietly(response.body());
                throw new IllegalArgumentException("Máy chủ ảnh trả về lỗi " + status);
            }
            long declared = response.headers().firstValueAsLong("Content-Length").orElse(-1);
            if (declared > MAX_BYTES) {
                closeQuietly(response.body());
                throw new IllegalArgumentException("Ảnh quá lớn (tối đa 10 MB)");
            }
            return readWithDeadline(response.body(), url);
        }
        throw new IllegalArgumentException("Liên kết ảnh chuyển hướng quá nhiều lần");
    }

    /** Doc than phan hoi toi da {@link #BODY_DEADLINE_SECONDS} giay: may chu nho giot khong giu luong mai. */
    private static byte[] readWithDeadline(InputStream body, String url) {
        CompletableFuture<byte[]> task = CompletableFuture.supplyAsync(() -> {
            try (InputStream in = body) {
                return in.readNBytes(MAX_BYTES + 1);
            } catch (IOException e) {
                throw new CompletionException(e);
            }
        });
        byte[] data;
        try {
            data = task.get(BODY_DEADLINE_SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            closeQuietly(body);
            task.cancel(true);
            throw new IllegalArgumentException("Tải ảnh quá lâu, đã hủy");
        } catch (InterruptedException e) {
            closeQuietly(body);
            Thread.currentThread().interrupt();
            throw new IllegalArgumentException("Bị gián đoạn khi tải ảnh");
        } catch (ExecutionException e) {
            throw new IllegalArgumentException("Không tải được ảnh từ " + shorten(url));
        }
        if (data.length > MAX_BYTES) {
            throw new IllegalArgumentException("Ảnh quá lớn (tối đa 10 MB)");
        }
        return data;
    }

    private static URI parse(String url) {
        URI uri;
        try {
            uri = URI.create(url == null ? "" : url.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Liên kết ảnh không hợp lệ: " + shorten(url));
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (!scheme.equals("http") && !scheme.equals("https")) {
            throw new IllegalArgumentException("Liên kết ảnh phải bắt đầu bằng http:// hoặc https://");
        }
        if (uri.getHost() == null || uri.getHost().isBlank() || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Liên kết ảnh không hợp lệ: " + shorten(url));
        }
        return uri;
    }

    private void checkHost(URI uri) {
        if (allowPrivateHosts) {
            return;
        }
        InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(uri.getHost());
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Không tải được ảnh từ địa chỉ này");
        }
        for (InetAddress address : addresses) {
            if (isInternal(address)) {
                throw new IllegalArgumentException("Không tải được ảnh từ địa chỉ này");
            }
        }
    }

    /** Loopback, "any", link-local, mang rieng (RFC1918, ULA IPv6), CGNAT, multicast. */
    static boolean isInternal(InetAddress a) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isLinkLocalAddress()
                || a.isSiteLocalAddress() || a.isMulticastAddress()) {
            return true;
        }
        byte[] b = a.getAddress();
        if (a instanceof Inet4Address) {
            int first = b[0] & 0xFF;
            int second = b[1] & 0xFF;
            return first == 0 || first >= 240
                    || (first == 100 && second >= 64 && second <= 127)
                    || (first == 192 && second == 0 && (b[2] & 0xFF) == 0)
                    || (first == 198 && (second == 18 || second == 19));
        }
        if (a instanceof Inet6Address) {
            if ((b[0] & 0xFE) == 0xFC) {
                return true;
            }
            // ::a.b.c.d, 64:ff9b::/96 (NAT64), 2002::/16 (6to4): nhung dia chi IPv4 ben trong
            boolean compat = true;
            for (int i = 0; i < 12; i++) {
                if (b[i] != 0) {
                    compat = false;
                    break;
                }
            }
            if (compat) {
                return true;
            }
            if (b[0] == 0x00 && b[1] == 0x64 && (b[2] & 0xFF) == 0xFF && (b[3] & 0xFF) == 0x9B) {
                return true;
            }
            return b[0] == 0x20 && b[1] == 0x02;
        }
        return false;
    }

    private static void closeQuietly(InputStream in) {
        try {
            in.close();
        } catch (IOException ignored) {
            // khong con gi de lam
        }
    }

    private static String shorten(String url) {
        if (url == null) {
            return "";
        }
        String t = url.trim();
        return t.length() <= 80 ? t : t.substring(0, 77) + "...";
    }
}
