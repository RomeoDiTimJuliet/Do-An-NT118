package com.example.demo.proxy;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;

/**
 * Chuyen tiep cac API Test sang Test Service noi bo (127.0.0.1:8083).
 *
 * <p>Auth Service la cong vao duy nhat cua Android app. Proxy giu nguyen
 * Bearer token de Test Service co the xac thuc lai nguoi dung qua Auth
 * Service (/api/v1/auth/me).
 *
 * <p>Response duoc chuyen tiep nguyen trang, khong parse envelope.
 */
@RestController
public class TestProxyController {

    private static final String[] PREFIXES = {
            "/api/v1/tests",
            "/api/v1/attempts",
            "/api/v1/public/tests"
    };

    // Cho phep payload bai thi lon hon, van gioi han de tranh request qua lon.
    static final int MAX_BODY_SIZE = 5 * 1024 * 1024;

    private final RestClient restClient;

    public TestProxyController(
            @Value("${app.test.base-url:http://127.0.0.1:8083}") String testBaseUrl,
            @Value("${app.test.proxy.connect-timeout-ms:2000}") int connectTimeoutMs,
            @Value("${app.test.proxy.read-timeout-ms:15000}") int readTimeoutMs
    ) {
        // HttpURLConnection (SimpleClientHttpRequestFactory) khong gui duoc PATCH.
        java.net.http.HttpClient http = java.net.http.HttpClient.newBuilder()
                .connectTimeout(java.time.Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(readTimeoutMs);

        this.restClient = RestClient.builder()
                .baseUrl(testBaseUrl)
                .requestFactory(factory)
                .build();
    }

    @RequestMapping({
            "/api/v1/tests",
            "/api/v1/tests/**",
            "/api/v1/attempts",
            "/api/v1/attempts/**",
            "/api/v1/public/tests",
            "/api/v1/public/tests/**"
    })
    public ResponseEntity<byte[]> forward(
            HttpServletRequest request
    ) throws IOException {

        if (request.getContentLengthLong() > MAX_BODY_SIZE) {
            return ProxyResponses.payloadTooLarge();
        }

        byte[] body = request.getInputStream().readNBytes(MAX_BODY_SIZE + 1);
        if (body.length > MAX_BODY_SIZE) {
            return ProxyResponses.payloadTooLarge();
        }

        if (ProxyRequests.truncated(request, body)) {
            return ProxyResponses.incomplete();
        }

        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        URI target = ProxyRequests.targetUri(request, PREFIXES);

        try {
            RestClient.RequestBodySpec spec = restClient
                    .method(method)
                    .uri(target)
                    .headers(headers -> {
                        String authorization =
                                request.getHeader(HttpHeaders.AUTHORIZATION);
                        if (authorization != null && !authorization.isBlank()) {
                            headers.set(HttpHeaders.AUTHORIZATION, authorization);
                        }

                        String contentType = request.getContentType();
                        if (contentType != null && !contentType.isBlank()) {
                            headers.set(HttpHeaders.CONTENT_TYPE, contentType);
                        }

                        String accept = request.getHeader(HttpHeaders.ACCEPT);
                        headers.set(
                                HttpHeaders.ACCEPT,
                                accept == null || accept.isBlank()
                                        ? MediaType.APPLICATION_JSON_VALUE
                                        : accept
                        );
                    });

            RestClient.RequestHeadersSpec<?> ready =
                    body.length == 0 ? spec : spec.body(body);

            return ready.exchange((outbound, inbound) -> {
                byte[] payload = ProxyResponses.readAll(inbound.getBody(), "Test Service");
                MediaType responseType = inbound.getHeaders().getContentType();

                ResponseEntity.BodyBuilder builder =
                        ResponseEntity.status(inbound.getStatusCode());

                if (responseType != null) {
                    builder.contentType(responseType);
                }

                return builder.body(payload.length == 0 ? null : payload);
            });

        } catch (ResourceAccessException ex) {
            return ProxyResponses.unavailable(
                    "Dịch vụ bài kiểm tra tạm thời không phản hồi. Vui lòng thử lại sau.");
        }
    }
}
