package com.example.demo.repository;

import com.example.demo.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface UserRepository
        extends JpaRepository<User, Long>,
        JpaSpecificationExecutor<User> {

    boolean existsByPhoneNumber(String phoneNumber);

    Optional<User> findByPhoneNumber(String phoneNumber);

    /**
     * Email duoc luu o dang chu thuong nen so sanh truc tiep la du.
     * Ten ham giu hau to IgnoreCase de nguoi doc hieu ngu nghia.
     */
    boolean existsByEmailIgnoreCase(String email);

    Optional<User> findByEmailIgnoreCase(String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT u FROM User u
    WHERE lower(u.email) = lower(:email)
    """)
    Optional<User> findByEmailIgnoreCaseForUpdate(
            @Param("email") String email
    );

    Optional<User> findByGoogleSub(String googleSub);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT u FROM User u
    WHERE u.googleSub = :googleSub
    """)
    Optional<User> findByGoogleSubForUpdate(
            @Param("googleSub") String googleSub
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
    SELECT u FROM User u
    WHERE u.phoneNumber = :phoneNumber
    """)
    Optional<User> findByPhoneNumberForUpdate(
            @Param("phoneNumber") String phoneNumber
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT u FROM User u
        WHERE u.id = :userId
        """)
    Optional<User> findByIdForUpdate(
            @Param("userId") Long userId
    );

    // ------------------------------------------------------------------
    // Truy van cho trang quan tri (admin)
    // ------------------------------------------------------------------

    long countByLockedTrue();

    long countByPhoneVerifiedTrue();

    long countByPhoneVerifiedFalse();

    long countByTotpEnabledTrue();

    long countByCreatedAtAfter(OffsetDateTime time);
}
