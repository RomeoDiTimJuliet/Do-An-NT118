package com.studyy.group.service;

import com.studyy.group.entity.DeviceToken;
import com.studyy.group.repository.DeviceTokenRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class DeviceService {

    private final DeviceTokenRepository tokens;

    public DeviceService(DeviceTokenRepository tokens) {
        this.tokens = tokens;
    }

    /** Một token chỉ thuộc một người: đăng nhập tài khoản khác trên cùng máy thì chuyển chủ. */
    public void register(long userId, String token) {
        String t = token.trim();
        tokens.findByToken(t).ifPresentOrElse(
                existing -> {
                    existing.assignTo(userId);
                    tokens.save(existing);
                },
                () -> tokens.save(new DeviceToken(userId, t)));
    }

    public void unregister(long userId, String token) {
        tokens.deleteByTokenAndUserId(token.trim(), userId);
    }
}
