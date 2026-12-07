package com.studyy.group.push;

import io.jsonwebtoken.Jwts;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.json.JsonParserFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Gửi FCM qua HTTP v1, xác thực bằng service account (JWT RS256 đổi lấy access token).
 * Không có file khoá ({@code FCM_CREDENTIALS_FILE}) thì tắt hẳn và chỉ ghi log, để dev/test
 * không cần Firebase. File khoá chỉ nằm trên VPS, không bao giờ đưa vào repo.
 */
@Component
public class FcmPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);
    private static final String SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

    private final String projectId;
    private final String clientEmail;
    private final PrivateKey privateKey;
    private final String tokenUri;
    private final String sendBaseUrl;
    private final RestClient http;

    private String accessToken;
    private Instant accessTokenExpiry = Instant.EPOCH;

    public FcmPushSender(
            @Value("${app.fcm.credentials-file:}") String credentialsFile,
            @Value("${app.fcm.send-base-url:https://fcm.googleapis.com}") String sendBaseUrl
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(5000);
        this.http = RestClient.builder().requestFactory(factory).build();
        this.sendBaseUrl = sendBaseUrl;

        String project = null;
        String email = null;
        PrivateKey key = null;
        String uri = null;
        if (credentialsFile != null && !credentialsFile.isBlank()) {
            try {
                Map<String, Object> json = JsonParserFactory.getJsonParser()
                        .parseMap(Files.readString(Path.of(credentialsFile), StandardCharsets.UTF_8));
                project = (String) json.get("project_id");
                email = (String) json.get("client_email");
                uri = (String) json.getOrDefault("token_uri", "https://oauth2.googleapis.com/token");
                key = parseKey((String) json.get("private_key"));
            } catch (Exception e) {
                log.error("Không đọc được FCM credentials ({}): push bị tắt", e.getClass().getSimpleName());
                project = null;
            }
        } else {
            log.warn("FCM_CREDENTIALS_FILE chưa đặt: push bị tắt");
        }
        this.projectId = project;
        this.clientEmail = email;
        this.privateKey = key;
        this.tokenUri = uri;
        if (project != null) {
            log.info("FCM bật cho project {}", project);
        }
    }

    public boolean enabled() {
        return projectId != null && privateKey != null;
    }

    @Override
    public List<String> send(Collection<String> tokens, Map<String, String> data) {
        List<String> invalid = new ArrayList<>();
        if (!enabled() || tokens.isEmpty()) {
            return invalid;
        }
        String bearer;
        try {
            bearer = accessToken();
        } catch (RuntimeException e) {
            log.warn("Không lấy được access token FCM: {}", e.getMessage());
            return invalid;
        }
        for (String token : tokens) {
            try {
                Map<String, Object> message = new LinkedHashMap<>();
                message.put("token", token);
                message.put("data", data);
                message.put("android", Map.of("priority", "HIGH", "ttl", "3600s"));
                http.post()
                        .uri(sendBaseUrl + "/v1/projects/{p}/messages:send", projectId)
                        .headers(h -> h.setBearerAuth(bearer))
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("message", message))
                        .retrieve()
                        .toBodilessEntity();
            } catch (RestClientResponseException e) {
                int status = e.getStatusCode().value();
                if (status == 404) {
                    // UNREGISTERED: app đã gỡ / token hết hạn. 400 không xoá vì có thể do chính tin gửi sai.
                    invalid.add(token);
                } else {
                    log.warn("FCM trả {}", status);
                }
            } catch (RestClientException e) {
                log.warn("Gửi FCM lỗi: {}", e.getMessage());
            }
        }
        return invalid;
    }

    private synchronized String accessToken() {
        Instant now = Instant.now();
        if (accessToken != null && now.isBefore(accessTokenExpiry.minusSeconds(60))) {
            return accessToken;
        }
        String assertion = Jwts.builder()
                .issuer(clientEmail)
                .claim("scope", SCOPE)
                .audience().single(tokenUri)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(privateKey, Jwts.SIG.RS256)
                .compact();
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("grant_type", "urn:ietf:params:oauth:grant-type:jwt-bearer");
        form.add("assertion", assertion);
        Map<?, ?> body = http.post()
                .uri(tokenUri)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(Map.class);
        if (body == null || body.get("access_token") == null) {
            throw new IllegalStateException("Phản hồi token rỗng");
        }
        accessToken = body.get("access_token").toString();
        long ttl = body.get("expires_in") instanceof Number n ? n.longValue() : 3300;
        accessTokenExpiry = now.plusSeconds(ttl);
        return accessToken;
    }

    static PrivateKey parseKey(String pem) throws Exception {
        String base64 = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64)));
    }
}
