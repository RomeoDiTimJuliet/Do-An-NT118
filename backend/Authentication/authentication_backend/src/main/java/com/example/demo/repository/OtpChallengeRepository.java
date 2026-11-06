package com.example.demo.repository;

import com.example.demo.entity.OtpChallenge;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface OtpChallengeRepository
        extends JpaRepository<OtpChallenge, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OtpChallenge>
    findTopByUser_IdAndPurposeOrderByCreatedAtDesc(
            Long userId,
            String purpose
    );
}
