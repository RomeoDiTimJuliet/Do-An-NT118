package com.example.demo.proxy;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProxyContractTest {
    @Test
    void stripsContextPathAndPreservesRawQueryAndEarliestPrefix() {
        var request = new MockHttpServletRequest("GET", "/ctx/api/v1/tests/api/v1/attempts");
        request.setQueryString("q=a%2Fb+z&x=1&x=2");
        var target = ProxyRequests.targetUri(request, new String[]{"/api/v1/attempts", "/api/v1/tests"});
        assertEquals("/api/v1/tests/api/v1/attempts?q=a%2Fb+z&x=1&x=2", target.toString());
    }

    @Test
    void preservesPayloadLimitResponse() {
        var response = ProxyResponses.payloadTooLarge();
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        assertArrayEquals("""
                {"success":false,"message":"Dữ liệu gửi lên quá lớn.","data":null}""".getBytes(StandardCharsets.UTF_8),
                response.getBody());
    }

    @Test
    void preservesInterruptedUploadResponse() {
        var response = ProxyResponses.incomplete();
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertArrayEquals("""
                {"success":false,"message":"Yêu cầu bị ngắt giữa chừng, dữ liệu chưa được lưu. Vui lòng thử lại.","data":null}""".getBytes(StandardCharsets.UTF_8),
                response.getBody());
    }

    @Test
    void distinguishesEmptyAndFailedUpstreamReads() {
        assertArrayEquals(new byte[0], ProxyResponses.readAll(null, "Test Service"));
        var failure = new IOException("interrupted");
        var stream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw failure;
            }
        };
        var error = assertThrows(IllegalStateException.class,
                () -> ProxyResponses.readAll(stream, "Study Service"));
        assertEquals("Không đọc được phản hồi từ Study Service", error.getMessage());
        assertSame(failure, error.getCause());
    }
}
