package com.studyy.meeting.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.SecretKey;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Hỏi LiveKit (Twirp RoomService) xem phòng nào đang có ai. Chỉ đọc. */
@Component
public class LiveKitRoomClient {

    public record RoomInfo(String name, int participants) {
    }

    private static final String BASE_PATH = "/twirp/livekit.RoomService/";

    private final RestClient http;
    private final String apiKey;
    private final SecretKey key;

    public LiveKitRoomClient(
            @Value("${app.livekit.url}") String url,
            @Value("${app.livekit.api-url:}") String apiUrl,
            @Value("${app.livekit.api-key}") String apiKey,
            @Value("${app.livekit.api-secret}") String apiSecret
    ) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.http = RestClient.builder()
                .baseUrl(apiUrl.isBlank() ? toHttp(url) : apiUrl)
                .requestFactory(factory)
                .build();
        this.apiKey = apiKey;
        this.key = Keys.hmacShaKeyFor(apiSecret.getBytes(StandardCharsets.UTF_8));
    }

    static String toHttp(String url) {
        if (url.startsWith("wss://")) {
            return "https://" + url.substring(6);
        }
        if (url.startsWith("ws://")) {
            return "http://" + url.substring(5);
        }
        return url;
    }

    /** Các phòng đang hoạt động (LiveKit chỉ liệt kê phòng còn người). */
    public List<RoomInfo> listRooms() {
        Map<?, ?> body = call("ListRooms", Map.of("roomList", true), Map.of());
        List<RoomInfo> out = new ArrayList<>();
        if (body != null && body.get("rooms") instanceof List<?> rooms) {
            for (Object o : rooms) {
                if (o instanceof Map<?, ?> r && r.get("name") != null) {
                    out.add(new RoomInfo(r.get("name").toString(), intOf(firstNonNull(
                            r.get("numParticipants"), r.get("num_participants")))));
                }
            }
        }
        return out;
    }

    /** Identity (userId dạng chuỗi) của những người đang ở trong phòng. */
    public List<String> participants(String room) {
        Map<?, ?> body = call("ListParticipants",
                Map.of("roomAdmin", true, "room", room), Map.of("room", room));
        List<String> out = new ArrayList<>();
        if (body != null && body.get("participants") instanceof List<?> ps) {
            for (Object o : ps) {
                if (o instanceof Map<?, ?> p && p.get("identity") != null) {
                    out.add(p.get("identity").toString());
                }
            }
        }
        return out;
    }

    /** Đá một người ra khỏi phòng (cần quyền roomAdmin). Người không còn trong phòng thì LiveKit báo 404, bỏ qua. */
    public void removeParticipant(String room, String identity) {
        try {
            call("RemoveParticipant", Map.of("roomAdmin", true, "room", room),
                    Map.of("room", room, "identity", identity));
        } catch (org.springframework.web.client.HttpClientErrorException.NotFound ignored) {
            // đã rời phòng
        }
    }

    private Map<?, ?> call(String method, Map<String, Object> grant, Map<String, Object> request) {
        Instant now = Instant.now();
        String token = Jwts.builder()
                .issuer(apiKey)
                .notBefore(Date.from(now.minusSeconds(5)))
                .expiration(Date.from(now.plusSeconds(60)))
                .claim("video", new LinkedHashMap<>(grant))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
        return http.post()
                .uri(BASE_PATH + method)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(Map.class);
    }

    private static Object firstNonNull(Object a, Object b) {
        return a != null ? a : b;
    }

    private static int intOf(Object o) {
        return o instanceof Number n ? n.intValue() : o == null ? 0 : Integer.parseInt(o.toString());
    }
}
