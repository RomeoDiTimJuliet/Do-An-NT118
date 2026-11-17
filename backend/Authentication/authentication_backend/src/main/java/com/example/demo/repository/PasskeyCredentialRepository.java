package com.example.demo.repository;

import com.example.demo.entity.PasskeyCredential;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PasskeyCredentialRepository
        extends JpaRepository<PasskeyCredential, Long> {

    @EntityGraph(attributePaths = "user")
    Optional<PasskeyCredential> findByCredentialId(String credentialId);

    @EntityGraph(attributePaths = "user")
    List<PasskeyCredential> findAllByUserHandle(String userHandle);

    List<PasskeyCredential> findAllByUser_IdOrderByCreatedAtDesc(Long userId);

    Optional<PasskeyCredential> findByIdAndUser_Id(Long id, Long userId);

    long countByUser_Id(Long userId);

    void deleteAllByUser_Id(Long userId);
}
