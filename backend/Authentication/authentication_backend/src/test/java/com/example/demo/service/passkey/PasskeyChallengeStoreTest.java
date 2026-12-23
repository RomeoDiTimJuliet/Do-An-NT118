package com.example.demo.service.passkey;

import com.example.demo.exception.AppException.TooManyAttemptsException;
import com.example.demo.service.passkey.PasskeyChallengeStore.Kind;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasskeyChallengeStoreTest {

    @Test
    void entryCanBeTakenOnlyOnce() {
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), new MutableClock());

        String id = store.put(Kind.AUTHENTICATION, null, "payload");

        assertEquals("payload",
                store.take(id, Kind.AUTHENTICATION, null, String.class).orElseThrow());
        assertTrue(store.take(id, Kind.AUTHENTICATION, null, String.class).isEmpty());
    }

    @Test
    void requestIdsAreUnique() {
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), new MutableClock());

        assertNotEquals(
                store.put(Kind.AUTHENTICATION, null, "a"),
                store.put(Kind.AUTHENTICATION, null, "a")
        );
    }

    @Test
    void entryExpiresAfterTtl() {
        MutableClock clock = new MutableClock();
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), clock);

        String id = store.put(Kind.AUTHENTICATION, null, "payload");
        clock.advance(Duration.ofMinutes(5));

        assertTrue(store.take(id, Kind.AUTHENTICATION, null, String.class).isEmpty());
        assertEquals(0, store.size());
    }

    @Test
    void wrongKindOrUserOrTypeIsRejectedAndStillConsumesTheEntry() {
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), new MutableClock());

        String wrongKind = store.put(Kind.REGISTRATION, 7L, "payload");
        assertTrue(store.take(wrongKind, Kind.AUTHENTICATION, 7L, String.class).isEmpty());
        assertTrue(store.take(wrongKind, Kind.REGISTRATION, 7L, String.class).isEmpty());

        String wrongUser = store.put(Kind.REGISTRATION, 7L, "payload");
        assertTrue(store.take(wrongUser, Kind.REGISTRATION, 8L, String.class).isEmpty());

        String wrongType = store.put(Kind.REGISTRATION, 7L, "payload");
        assertTrue(store.take(wrongType, Kind.REGISTRATION, 7L, Integer.class).isEmpty());
    }

    @Test
    void blankOrUnknownIdsYieldEmpty() {
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), new MutableClock());

        assertTrue(store.take(null, Kind.AUTHENTICATION, null, String.class).isEmpty());
        assertTrue(store.take(" ", Kind.AUTHENTICATION, null, String.class).isEmpty());
        assertTrue(store.take("khong-co", Kind.AUTHENTICATION, null, String.class).isEmpty());
    }

    @Test
    void storeRefusesNewEntriesWhenFullOfLiveEntries() {
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), new MutableClock());

        for (int i = 0; i < PasskeyChallengeStore.MAX_ENTRIES; i++) {
            store.put(Kind.AUTHENTICATION, null, "x");
        }

        assertThrows(TooManyAttemptsException.class,
                () -> store.put(Kind.AUTHENTICATION, null, "x"));
    }

    @Test
    void fullStoreRecoversOnceEntriesExpire() {
        MutableClock clock = new MutableClock();
        PasskeyChallengeStore store =
                new PasskeyChallengeStore(Duration.ofMinutes(5), clock);

        for (int i = 0; i < PasskeyChallengeStore.MAX_ENTRIES; i++) {
            store.put(Kind.AUTHENTICATION, null, "x");
        }

        clock.advance(Duration.ofMinutes(6));

        store.put(Kind.AUTHENTICATION, null, "x");
        assertEquals(1, store.size());
    }

    @Test
    void nonPositiveTtlIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new PasskeyChallengeStore(Duration.ZERO, new MutableClock()));
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
