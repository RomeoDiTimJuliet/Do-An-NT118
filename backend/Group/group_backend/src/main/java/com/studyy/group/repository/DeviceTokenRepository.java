package com.studyy.group.repository;

import com.studyy.group.entity.DeviceToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DeviceTokenRepository extends JpaRepository<DeviceToken, Long> {

    Optional<DeviceToken> findByToken(String token);

    List<DeviceToken> findByUserIdIn(Collection<Long> userIds);

    @Transactional
    void deleteByTokenIn(Collection<String> tokens);

    @Transactional
    void deleteByTokenAndUserId(String token, Long userId);
}
