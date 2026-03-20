package com.sagbox.auth.repository;

import com.sagbox.auth.entity.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for RefreshToken entity.
 *
 * The @Query annotation lets you write custom JPQL (Java Persistence Query Language)
 * when the method name convention isn't expressive enough.
 * JPQL looks like SQL but operates on entity classes, not table names.
 */
@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, String> {

    Optional<RefreshToken> findByToken(String token);

    // @Modifying marks this as an UPDATE/DELETE query (not a SELECT).
    // @Query with JPQL: "UPDATE RefreshToken rt" operates on the entity class.
    // This revokes all tokens for a user (e.g., on password change or "logout everywhere").
    @Modifying
    @Query("UPDATE RefreshToken rt SET rt.revokedAt = CURRENT_TIMESTAMP WHERE rt.user.id = :userId AND rt.revokedAt IS NULL")
    void revokeAllByUserId(String userId);
}
