package com.studyy.meeting.service;

import com.studyy.meeting.client.LiveKitRoomClient;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Theo dõi ai đang ở trong phòng họp của từng nhóm (phòng {@code group-<id>}). Mỗi vài giây hỏi
 * LiveKit; khi tập người của một nhóm đổi thì báo Group service để nó đẩy / gỡ thông báo.
 */
@Component
public class RoomPresence {

    private static final Logger log = LoggerFactory.getLogger(RoomPresence.class);
    private static final Pattern GROUP_ROOM = Pattern.compile("group-([0-9]{1,18})");

    private final LiveKitRoomClient livekit;
    private final RestClient group;
    private final String secret;

    /** groupId -> userId đang trong phòng (lần quét gần nhất). */
    private final Map<Long, Set<Long>> current = new ConcurrentHashMap<>();
    /** Nhóm báo Group không được: thử lại ở lần quét sau. */
    private final Set<Long> unreported = ConcurrentHashMap.newKeySet();

    public RoomPresence(
            LiveKitRoomClient livekit,
            @Value("${app.group.base-url:http://127.0.0.1:8086}") String groupBaseUrl,
            @Value("${app.internal.secret:}") String secret
    ) {
        this.livekit = livekit;
        this.secret = secret;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.group = RestClient.builder().baseUrl(groupBaseUrl).requestFactory(factory).build();
    }

    /** Người đang trong phòng của nhóm (rỗng nếu không ai). */
    public Set<Long> inRoom(long groupId) {
        return current.getOrDefault(groupId, Set.of());
    }

    @Scheduled(fixedDelayString = "${app.presence.poll-ms:5000}", initialDelayString = "${app.presence.poll-ms:5000}")
    public void poll() {
        if (!"true".equals(System.getProperty("studyy.presence.disabled"))) {
            try {
                refresh(snapshot());
            } catch (RuntimeException e) {
                log.warn("Không quét được phòng LiveKit: {}", e.getMessage());
            }
        }
    }

    private Map<Long, Set<Long>> snapshot() {
        Map<Long, Set<Long>> now = new HashMap<>();
        for (LiveKitRoomClient.RoomInfo room : livekit.listRooms()) {
            Matcher m = GROUP_ROOM.matcher(room.name());
            if (!m.matches() || room.participants() <= 0) {
                continue;
            }
            Set<Long> users = new TreeSet<>();
            for (String identity : livekit.participants(room.name())) {
                try {
                    users.add(Long.parseLong(identity));
                } catch (NumberFormatException ignored) {
                    // identity lạ (không phải userId) thì bỏ qua
                }
            }
            if (!users.isEmpty()) {
                now.put(Long.parseLong(m.group(1)), users);
            }
        }
        return now;
    }

    /** Tách ra để test không cần LiveKit. */
    void refresh(Map<Long, Set<Long>> now) {
        Set<Long> groups = new HashSet<>(current.keySet());
        groups.addAll(now.keySet());
        groups.addAll(unreported);
        for (Long groupId : groups) {
            Set<Long> before = current.getOrDefault(groupId, Set.of());
            Set<Long> after = now.getOrDefault(groupId, Set.of());
            if (before.equals(after) && !unreported.contains(groupId)) {
                continue;
            }
            if (after.isEmpty()) {
                current.remove(groupId);
            } else {
                current.put(groupId, after);
            }
            if (report(groupId, after)) {
                unreported.remove(groupId);
            } else {
                unreported.add(groupId);
            }
        }
    }

    private boolean report(long groupId, Set<Long> users) {
        if (secret.isBlank()) {
            return true;
        }
        try {
            group.post()
                    .uri("/internal/rooms/{id}", groupId)
                    .header("X-Internal-Secret", secret)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("userIds", List.copyOf(users)))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (RestClientException e) {
            log.warn("Không báo được Group service về phòng {}: {}", groupId, e.getMessage());
            return false;
        }
    }
}
