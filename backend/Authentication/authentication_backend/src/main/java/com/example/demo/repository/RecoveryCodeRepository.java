package com.example.demo.repository;

import com.example.demo.entity.RecoveryCode;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecoveryCodeRepository
        extends JpaRepository<RecoveryCode, Long> {

    List<RecoveryCode> findAllByUser_IdAndUsedAtIsNull(Long userId);

    void deleteAllByUser_Id(Long userId);

    long countByUser_IdAndUsedAtIsNull(Long userId);
}