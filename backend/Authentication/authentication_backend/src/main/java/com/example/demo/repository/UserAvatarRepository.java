package com.example.demo.repository;

import com.example.demo.entity.UserAvatar;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

public interface UserAvatarRepository extends JpaRepository<UserAvatar, Long> {

    /** Chi lay moc cap nhat (khong keo anh) de /auth/me nhe. */
    @Query("select a.updatedAt from UserAvatar a where a.userId = :userId")
    Optional<OffsetDateTime> findUpdatedAtByUserId(@Param("userId") Long userId);
}
