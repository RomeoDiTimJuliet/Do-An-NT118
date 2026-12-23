package com.example.demo.proxy;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

final class ProxyResponses {

    private ProxyResponses() {}

    static byte[] readAll(InputStream stream, String service) {
        if (stream == null) {
            return new byte[0];
        }

        try {
            return stream.readAllBytes();
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Không đọc được phản hồi từ " + service,
                    ex
            );
        }
    }

    static ResponseEntity<byte[]> incomplete() {
        return error(HttpStatus.BAD_REQUEST,
                "Yêu cầu bị ngắt giữa chừng, dữ liệu chưa được lưu. Vui lòng thử lại.");
    }

    static ResponseEntity<byte[]> payloadTooLarge() {
        return error(HttpStatus.PAYLOAD_TOO_LARGE, "Dữ liệu gửi lên quá lớn.");
    }

    static ResponseEntity<byte[]> unavailable(String message) {
        return error(HttpStatus.SERVICE_UNAVAILABLE, message);
    }

    private static ResponseEntity<byte[]> error(HttpStatus status, String message) {
        byte[] body = ("{\"success\":false,\"message\":\"" + message + "\",\"data\":null}")
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body);
    }
}
