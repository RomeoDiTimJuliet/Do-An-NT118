package com.studyy.meeting.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/** Group service giả (HttpServer) để xem RoomPresence báo gì và khi nào. */
class RoomPresenceTest {

    private HttpServer groupServer;
    private final List<String> reports = new CopyOnWriteArrayList<>();
    private final AtomicInteger status = new AtomicInteger(200);
    private RoomPresence presence;

    @BeforeEach
    void start() throws Exception {
        groupServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        groupServer.createContext("/internal/rooms/", ex -> {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            reports.add(ex.getRequestURI().getPath() + " " + ex.getRequestHeaders().getFirst("X-Internal-Secret")
                    + " " + body);
            ex.sendResponseHeaders(status.get(), -1);
            ex.close();
        });
        groupServer.start();
        String base = "http://127.0.0.1:" + groupServer.getAddress().getPort();
        LiveKitRoomClient unusedLiveKit = new LiveKitRoomClient(
                "wss://livekit.test", "", "key", "test-secret-test-secret-test-secret-12345");
        presence = new RoomPresence(unusedLiveKit, base, "s3cret");
    }

    @AfterEach
    void stop() {
        groupServer.stop(0);
    }

    @Test
    void reportsWhenSomeoneJoinsThenWhenRoomEmpties() {
        presence.refresh(Map.of(7L, Set.of(1L)));
        presence.refresh(Map.of(7L, Set.of(1L)));      // không đổi: không báo lại
        presence.refresh(Map.of());                     // hết người

        assertEquals(2, reports.size());
        assertTrue(reports.get(0).startsWith("/internal/rooms/7 s3cret"));
        assertTrue(reports.get(0).contains("[1]"));
        assertTrue(reports.get(1).contains("[]"));
        assertTrue(presence.inRoom(7L).isEmpty());
    }

    @Test
    void reportsWhenMembershipOfTheRoomChanges() {
        presence.refresh(Map.of(7L, Set.of(1L)));
        presence.refresh(Map.of(7L, Set.of(1L, 2L)));

        assertEquals(2, reports.size());
        assertEquals(Set.of(1L, 2L), presence.inRoom(7L));
    }

    @Test
    void retriesNextScanWhenGroupServiceFails() {
        status.set(500);
        presence.refresh(Map.of(7L, Set.of(1L)));
        assertEquals(1, reports.size());

        status.set(200);
        presence.refresh(Map.of(7L, Set.of(1L)));       // cùng tập nhưng lần trước chưa báo được
        assertEquals(2, reports.size());

        presence.refresh(Map.of(7L, Set.of(1L)));       // đã báo xong: yên lặng
        assertEquals(2, reports.size());
    }

    @Test
    void independentGroupsAreTrackedSeparately() {
        presence.refresh(Map.of(7L, Set.of(1L), 8L, Set.of(2L)));
        presence.refresh(Map.of(8L, Set.of(2L)));

        List<String> paths = new ArrayList<>(reports.stream().map(r -> r.split(" ")[0]).toList());
        paths.sort(String::compareTo);
        assertEquals(List.of("/internal/rooms/7", "/internal/rooms/7", "/internal/rooms/8"), paths);
        assertTrue(presence.inRoom(7L).isEmpty());
        assertEquals(Set.of(2L), presence.inRoom(8L));
    }

    @Test
    void liveKitUrlIsConvertedToHttp() {
        assertEquals("https://x.example", LiveKitRoomClient.toHttp("wss://x.example"));
        assertEquals("http://127.0.0.1:7880", LiveKitRoomClient.toHttp("ws://127.0.0.1:7880"));
    }
}
