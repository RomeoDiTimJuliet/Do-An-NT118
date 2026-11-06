package com.example.demo.repository;

import com.example.demo.entity.AuthSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface AuthSessionRepository
        extends JpaRepository<AuthSession, Long> {

    boolean existsByIdAndUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
            Long sessionId,
            Long userId,
            OffsetDateTime now
    );

    @Modifying(flushAutomatically = true)
    @Query("""
    UPDATE AuthSession s
    SET s.revokedAt = :now
    WHERE s.user.id = :userId
      AND s.revokedAt IS NULL
    """)
    int revokeAllActiveSessionsForUser(
            @Param("userId") Long userId,
            @Param("now") OffsetDateTime now
    );

}
