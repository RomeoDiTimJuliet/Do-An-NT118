package com.studyy.group.service;

import com.studyy.group.entity.DeviceToken;
import com.studyy.group.repository.DeviceTokenRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class DeviceService {

    private final DeviceTokenRepository tokens;

    public DeviceService(DeviceTokenRepository tokens) {
        this.tokens = tokens;
    }

    /**
     * Một token chỉ thuộc một người: đăng nhập tài khoản khác trên cùng máy thì chuyển chủ.
     *
     * <p>App có thể gửi cùng một token từ hai nơi gần như đồng thời (mở app và FCM đổi token),
     * nên hai yêu cầu cùng chèn một dòng mới. Không bọc trong một giao dịch lớn để lần chèn
     * trùng ném lỗi ngay, rồi đọc lại dòng đã có và gán cho người dùng hiện tại.
     */
    public void register(long userId, String token) {
        String t = token.trim();
        try {
            upsert(userId, t);
        } catch (DataIntegrityViolationException raced) {
            upsert(userId, t);
        }
    }

    private void upsert(long userId, String token) {
        tokens.findByToken(token).ifPresentOrElse(
                existing -> {
                    existing.assignTo(userId);
                    tokens.save(existing);
                },
                () -> tokens.save(new DeviceToken(userId, token)));
    }

    public void unregister(long userId, String token) {
        tokens.deleteByTokenAndUserId(token.trim(), userId);
    }
}
