package com.studyy.meeting.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class LiveKitRoomClientTest {

    @Test
    void liveKitUrlIsConvertedToHttp() {
        assertEquals("https://x.example", LiveKitRoomClient.toHttp("wss://x.example"));
        assertEquals("http://127.0.0.1:7880", LiveKitRoomClient.toHttp("ws://127.0.0.1:7880"));
    }
}
