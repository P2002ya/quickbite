package com.quickbite.repository;

import com.quickbite.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Repository for single-use SHA-256 hashed password reset tokens.
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    long countByUser_IdAndCreatedAtAfter(Long userId, LocalDateTime cutoff);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
        UPDATE PasswordResetToken t
        SET t.invalidatedAt = :now
        WHERE t.user.id = :userId
          AND t.usedAt IS NULL
          AND t.invalidatedAt IS NULL
        """)
    int invalidateActiveTokensForUser(
            @Param("userId") Long userId,
            @Param("now") LocalDateTime now
    );
}
