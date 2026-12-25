package com.studyy.group.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Gọi endpoint nội bộ của Meeting (loopback, kèm {@code X-Internal-Secret}). Lỗi chỉ ghi log. */
@Component
public class HttpMeetingKicker implements MeetingKicker {

    private static final Logger log = LoggerFactory.getLogger(HttpMeetingKicker.class);

    private final RestClient meeting;
    private final String secret;

    public HttpMeetingKicker(
            @Value("${app.meeting.base-url:}") String baseUrl,
            @Value("${app.internal.secret:}") String secret
    ) {
        this.secret = secret;
        if (baseUrl.isBlank()) {
            this.meeting = null;
            return;
        }
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(2000);
        factory.setReadTimeout(3000);
        this.meeting = RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build();
    }

    @Override
    public void kick(long groupId, long userId) {
        if (meeting == null || secret.isBlank()) {
            return;
        }
        try {
            meeting.post()
                    .uri("/internal/rooms/{g}/kick/{u}", groupId, userId)
                    .header("X-Internal-Secret", secret)
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException e) {
            log.warn("Không báo được Meeting service đá user {} khỏi phòng {}: {}", userId, groupId, e.getMessage());
        }
    }
}
