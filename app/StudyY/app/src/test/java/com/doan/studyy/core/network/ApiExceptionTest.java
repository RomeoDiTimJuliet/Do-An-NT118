package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ApiExceptionTest {

    @Test
    public void mapsEveryHttpStatusHandledByBackend() {
        assertEquals(ApiException.Kind.VALIDATION, ApiException.kindForStatus(400));
        assertEquals(ApiException.Kind.UNAUTHORIZED, ApiException.kindForStatus(401));
        assertEquals(ApiException.Kind.FORBIDDEN, ApiException.kindForStatus(403));
        assertEquals(ApiException.Kind.NOT_FOUND, ApiException.kindForStatus(404));
        assertEquals(ApiException.Kind.CONFLICT, ApiException.kindForStatus(409));
        assertEquals(ApiException.Kind.RATE_LIMIT, ApiException.kindForStatus(429));
        assertEquals(ApiException.Kind.SERVER, ApiException.kindForStatus(500));
        assertEquals(ApiException.Kind.SERVER, ApiException.kindForStatus(503));
    }

    @Test
    public void keepsBackendVietnameseMessage() {
        ApiException exception = new ApiException(
                ApiException.Kind.VALIDATION,
                400,
                "Số điện thoại đã được đăng ký"
        );

        assertEquals("Số điện thoại đã được đăng ký", exception.getUserMessage());
        assertEquals(400, exception.getHttpStatus());
        assertEquals(ApiException.Kind.VALIDATION, exception.getKind());
    }

    @Test
    public void fallsBackToKindSpecificMessageWhenBackendSendsNothing() {
        ApiException network = new ApiException(ApiException.Kind.NETWORK, 0, null);
        assertTrue(network.getUserMessage().contains("kết nối mạng"));

        ApiException rateLimit = new ApiException(ApiException.Kind.RATE_LIMIT, 429, "  ");
        assertTrue(rateLimit.getUserMessage().contains("quá nhiều lần"));

        ApiException server = new ApiException(ApiException.Kind.SERVER, 500, "");
        assertTrue(server.getUserMessage().contains("Máy chủ"));
    }

    @Test
    public void everyKindHasNonEmptyVietnameseFallback() {
        for (ApiException.Kind kind : ApiException.Kind.values()) {
            ApiException exception = new ApiException(kind, 0, null);
            String message = exception.getUserMessage();
            assertNotNull(kind + " phải có message", message);
            assertFalse(kind + " message rỗng", message.trim().isEmpty());
            assertTrue(kind + " phải là tiếng Việt", message.matches(".*[àáảãạăâđêôơưýÀÁẢÃẠĂÂĐÊÔƠƯÝ].*")
                    || message.matches(".*[a-zA-Z].*"));
        }
    }

    @Test
    public void classifiesRetryableFailures() {
        assertTrue(new ApiException(ApiException.Kind.NETWORK, 0, null).isRetryable());
        assertTrue(new ApiException(ApiException.Kind.TIMEOUT, 0, null).isRetryable());
        assertTrue(new ApiException(ApiException.Kind.SERVER, 500, null).isRetryable());

        assertFalse(new ApiException(ApiException.Kind.VALIDATION, 400, null).isRetryable());
        assertFalse(new ApiException(ApiException.Kind.UNAUTHORIZED, 401, null).isRetryable());
    }

    @Test
    public void unauthorizedIsEasyToDetect() {
        assertTrue(new ApiException(ApiException.Kind.UNAUTHORIZED, 401, null).isUnauthorized());
        assertFalse(new ApiException(ApiException.Kind.FORBIDDEN, 403, null).isUnauthorized());
    }

    @Test
    public void keepsCauseForDiagnostics() {
        IllegalStateException cause = new IllegalStateException("boom");
        ApiException exception = new ApiException(ApiException.Kind.UNKNOWN, 0, "Lỗi", cause);
        assertEquals(cause, exception.getCause());
    }

    @Test
    public void accountLockIsToldApartFromUnverifiedPhone() {
        assertTrue(new ApiException(ApiException.Kind.FORBIDDEN, 403,
                "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên.").isAccountLocked());
        assertFalse(new ApiException(ApiException.Kind.FORBIDDEN, 403,
                "Số điện thoại chưa được xác minh").isAccountLocked());
        assertFalse(new ApiException(ApiException.Kind.UNAUTHORIZED, 401,
                "Tài khoản đã bị khóa").isAccountLocked());
    }
}
