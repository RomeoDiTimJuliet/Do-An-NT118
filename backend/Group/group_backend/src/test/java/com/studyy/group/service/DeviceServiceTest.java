package com.studyy.group.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.studyy.group.repository.DeviceTokenRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

@SpringBootTest
@ActiveProfiles("test")
class DeviceServiceTest {

    @Autowired
    DeviceService service;
    @Autowired
    DeviceTokenRepository repository;

    @Test
    void sameTokenRegisteredConcurrentlyNeverFailsAndEndsUpWithOneRow() throws Exception {
        String token = "race-token";
        repository.deleteByTokenAndUserId(token, 1L);
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            long user = 100 + i;
            results.add(pool.submit(() -> {
                start.await();
                service.register(user, token);
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : results) {
            f.get();
        }
        pool.shutdown();

        assertEquals(1, repository.findAll().stream().filter(d -> token.equals(d.getToken())).count());
        repository.findByToken(token).ifPresent(d -> assertTrue(d.getUserId() >= 100 && d.getUserId() < 108));
    }
}
