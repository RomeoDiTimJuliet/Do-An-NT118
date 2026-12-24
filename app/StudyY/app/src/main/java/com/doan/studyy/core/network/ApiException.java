package com.doan.studyy.core.network;

/**
 * Lỗi duy nhất mà tầng network ném ra. UI chỉ cần bắt {@link ApiException}
 * là đủ, không phải phân biệt IOException / JSONException / HTTP status.
 *
 * <p>{@link #getUserMessage()} luôn là câu tiếng Việt đọc được trực tiếp
 * trên màn hình. Khi backend trả về envelope {@code success=false} thì đây
 * chính là {@code message} của backend (đã được viết cho người dùng đọc).
 */
public final class ApiException extends Exception {

    /** Nhóm lỗi, để UI quyết định cách xử lý (hiện dialog, đẩy về login...). */
    public enum Kind {
        /** Không có kết nối mạng, DNS lỗi, mất kết nối giữa chừng. */
        NETWORK,
        /** Kết nối được nhưng quá thời gian chờ. */
        TIMEOUT,
        /** 401 - chưa đăng nhập, token hết hạn hoặc sai mật khẩu. */
        UNAUTHORIZED,
        /** 403 - chưa xác minh số điện thoại hoặc tài khoản bị khóa. */
        FORBIDDEN,
        /** 404 - không tìm thấy tài nguyên. */
        NOT_FOUND,
        /** 409 - xung đột trạng thái (ví dụ TOTP đã bật). */
        CONFLICT,
        /** 429 - nhập sai quá nhiều lần, phải đợi. */
        RATE_LIMIT,
        /** 400 - dữ liệu gửi lên không hợp lệ. */
        VALIDATION,
        /** 5xx - lỗi phía máy chủ. */
        SERVER,
        /** Response không đúng định dạng envelope. */
        PARSE,
        /** Lỗi khác không phân loại được. */
        UNKNOWN
    }

    private final Kind kind;
    private final int httpStatus;
    private final String userMessage;

    public ApiException(Kind kind, int httpStatus, String userMessage) {
        this(kind, httpStatus, userMessage, null);
    }

    public ApiException(Kind kind, int httpStatus, String userMessage, Throwable cause) {
        super(userMessage == null ? kind.name() : userMessage, cause);
        this.kind = kind;
        this.httpStatus = httpStatus;
        this.userMessage = (userMessage == null || userMessage.trim().isEmpty())
                ? defaultMessageFor(kind)
                : userMessage;
    }

    public Kind getKind() {
        return kind;
    }

    /** HTTP status thực tế, hoặc 0 khi lỗi xảy ra trước khi có response. */
    public int getHttpStatus() {
        return httpStatus;
    }

    /** Câu tiếng Việt hiện trực tiếp trên UI. Không bao giờ null. */
    public String getUserMessage() {
        return userMessage;
    }

    public boolean isUnauthorized() {
        return kind == Kind.UNAUTHORIZED;
    }

    /**
     * 403 do quản trị viên khóa tài khoản (khác 403 "chưa xác minh số điện thoại"). Backend dùng
     * chung mã 403, nên phân biệt bằng câu thông báo "đã bị khóa" mà chính backend viết.
     */
    public boolean isAccountLocked() {
        return kind == Kind.FORBIDDEN && userMessage.toLowerCase(java.util.Locale.ROOT).contains("bị khóa");
    }

    /** Lỗi tạm thời: có thể thử lại được mà không cần đợi thao tác người dùng. */
    public boolean isRetryable() {
        return kind == Kind.NETWORK || kind == Kind.TIMEOUT || kind == Kind.SERVER;
    }

    /** Ánh xạ HTTP status sang nhóm lỗi. */
    public static Kind kindForStatus(int status) {
        if (status == 400) {
            return Kind.VALIDATION;
        }
        if (status == 401) {
            return Kind.UNAUTHORIZED;
        }
        if (status == 403) {
            return Kind.FORBIDDEN;
        }
        if (status == 404) {
            return Kind.NOT_FOUND;
        }
        if (status == 409) {
            return Kind.CONFLICT;
        }
        if (status == 429) {
            return Kind.RATE_LIMIT;
        }
        if (status >= 500) {
            return Kind.SERVER;
        }
        if (status >= 400) {
            return Kind.UNKNOWN;
        }
        return Kind.UNKNOWN;
    }

    static String defaultMessageFor(Kind kind) {
        switch (kind) {
            case NETWORK:
                return "Không có kết nối mạng. Vui lòng kiểm tra Wi-Fi hoặc dữ liệu di động.";
            case TIMEOUT:
                return "Máy chủ phản hồi quá lâu. Vui lòng thử lại.";
            case UNAUTHORIZED:
                return "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.";
            case FORBIDDEN:
                return "Bạn không có quyền thực hiện thao tác này.";
            case NOT_FOUND:
                return "Không tìm thấy dữ liệu yêu cầu.";
            case CONFLICT:
                return "Dữ liệu đã thay đổi ở nơi khác. Vui lòng tải lại.";
            case RATE_LIMIT:
                return "Bạn đã thử quá nhiều lần. Vui lòng thử lại sau.";
            case VALIDATION:
                return "Dữ liệu không hợp lệ. Vui lòng kiểm tra lại.";
            case SERVER:
                return "Máy chủ đang gặp sự cố. Vui lòng thử lại sau.";
            case PARSE:
                return "Máy chủ trả về dữ liệu không đúng định dạng.";
            case UNKNOWN:
            default:
                return "Đã xảy ra lỗi. Vui lòng thử lại.";
        }
    }
}
