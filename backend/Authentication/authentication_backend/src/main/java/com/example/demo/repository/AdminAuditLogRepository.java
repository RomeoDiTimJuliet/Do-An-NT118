package com.example.demo.repository;

import com.example.demo.entity.AdminAuditLog;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AdminAuditLogRepository
        extends JpaRepository<AdminAuditLog, Long> {

    Page<AdminAuditLog> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<AdminAuditLog> findAllByTargetUserIdOrderByCreatedAtDesc(
            Long targetUserId,
            Pageable pageable
    );

    long countByTargetUserId(Long targetUserId);
}
