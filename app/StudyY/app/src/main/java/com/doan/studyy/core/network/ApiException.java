package com.doan.studyy.core.network;

/**
 * Loi duy nhat ma tang network nem ra. UI chi can bat {@link ApiException}
 * la du, khong phai phan biet IOException / JSONException / HTTP status.
 *
 * <p>{@link #getUserMessage()} luon la cau tieng Viet doc duoc truc tiep
 * tren man hinh. Khi backend tra ve envelope {@code success=false} thi day
 * chinh la {@code message} cua backend (da duoc viet cho nguoi dung doc).
 */
public final class ApiException extends Exception {

    /** Nhom loi, de UI quyet dinh cach xu ly (hien dialog, day ve login...). */
    public enum Kind {
        /** Khong co ket noi mang, DNS loi, mat ket noi giua chung. */
        NETWORK,
        /** Ket noi duoc nhung qua thoi gian cho. */
        TIMEOUT,
        /** 401 - chua dang nhap, token het han hoac sai mat khau. */
        UNAUTHORIZED,
        /** 403 - chua xac minh so dien thoai hoac tai khoan bi khoa. */
        FORBIDDEN,
        /** 404 - khong tim thay tai nguyen. */
        NOT_FOUND,
        /** 409 - xung dot trang thai (vi du TOTP da bat). */
        CONFLICT,
        /** 429 - nhap sai qua nhieu lan, phai doi. */
        RATE_LIMIT,
        /** 400 - du lieu gui len khong hop le. */
        VALIDATION,
        /** 5xx - loi phia may chu. */
        SERVER,
        /** Response khong dung dinh dang envelope. */
        PARSE,
        /** Loi khac khong phan loai duoc. */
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

    /** HTTP status thuc te, hoac 0 khi loi xay ra truoc khi co response. */
    public int getHttpStatus() {
        return httpStatus;
    }

    /** Cau tieng Viet hien truc tiep tren UI. Khong bao gio null. */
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

    /** Loi tam thoi: co the thu lai duoc ma khong can doi thao tac nguoi dung. */
    public boolean isRetryable() {
        return kind == Kind.NETWORK || kind == Kind.TIMEOUT || kind == Kind.SERVER;
    }

    /** Anh xa HTTP status sang nhom loi. */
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
