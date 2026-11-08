package com.doan.studyy.core.network;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.junit.Test;

public class ApiResponseTest {

    @Test
    public void successEnvelopeExposesData() {
        ApiResponse<String> response = new ApiResponse<>(true, "Xác thực thành công", "payload");

        assertTrue(response.isSuccess());
        assertTrue(response.hasData());
        assertEquals("Xác thực thành công", response.getMessage());
        assertEquals("payload", response.getData());
    }

    @Test
    public void dataIsNullForEndpointsWithoutPayload() {
        ApiResponse<Void> response = new ApiResponse<>(true, "Đăng xuất thành công", null);

        assertTrue(response.isSuccess());
        assertFalse(response.hasData());
        assertNull(response.getData());
    }

    @Test
    public void failedEnvelopeKeepsBackendMessage() throws Exception {
        ApiResponse<Void> response = new ApiResponse<>(false, "Mã xác thực không đúng hoặc đã hết hiệu lực", null);

        assertFalse(response.isSuccess());
        try {
            response.requireData();
            fail("Phải ném ApiException khi success=false");
        } catch (ApiException e) {
            assertEquals("Mã xác thực không đúng hoặc đã hết hiệu lực", e.getUserMessage());
            assertEquals(ApiException.Kind.VALIDATION, e.getKind());
        }
    }

    @Test
    public void requireDataFailsWhenSuccessButDataMissing() {
        ApiResponse<String> response = new ApiResponse<>(true, "ok", null);

        try {
            response.requireData();
            fail("Phải ném ApiException khi data null");
        } catch (ApiException e) {
            assertEquals(ApiException.Kind.PARSE, e.getKind());
            assertTrue(e.getUserMessage().contains("không trả về dữ liệu"));
        }
    }

    @Test
    public void requireDataReturnsValueOnSuccess() throws Exception {
        ApiResponse<String> response = new ApiResponse<>(true, "ok", "value");
        assertEquals("value", response.requireData());
    }

    @Test
    public void messageMayBeNullWithoutBreakingAnything() {
        ApiResponse<String> response = new ApiResponse<>(true, null, "value");
        assertNull(response.getMessage());
        assertEquals("value", response.getData());
    }

    @Test
    public void requireDataFallsBackWhenBackendMessageIsBlank() {
        ApiResponse<Void> response = new ApiResponse<>(false, "   ", null);
        try {
            response.requireData();
            fail();
        } catch (ApiException e) {
            assertFalse(e.getUserMessage().trim().isEmpty());
        }
    }

    @Test
    public void sameDataInstanceIsReturned() {
        Object payload = new Object();
        ApiResponse<Object> response = new ApiResponse<>(true, "ok", payload);
        assertSame(payload, response.getData());
    }
}
