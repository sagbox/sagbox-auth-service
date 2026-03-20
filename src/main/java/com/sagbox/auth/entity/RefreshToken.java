package com.sagbox.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

/**
 * Maps to the "refresh_tokens" table.
 *
 * Refresh tokens are opaque UUIDs stored in the database.
 * Unlike access tokens (which are JWTs verified by signature),
 * refresh tokens must be looked up in the DB to verify validity.
 *
 * Lifecycle:
 * 1. Created on login (one per session/device)
 * 2. Used to get a new access token when the old one expires
 * 3. Rotated on each use (old one revoked, new one issued) — prevents replay attacks
 * 4. Revoked on logout
 * 5. Expired after 7 days
 */
@Entity
@Table(name = "refresh_tokens", schema = "sagbox_auth")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefreshToken {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(unique = true, nullable = false)
    private String token;

    // FetchType.LAZY — don't load the User object until you actually access it.
    // This avoids unnecessary database queries.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    // null = not revoked (still valid). Non-null = revoked at this timestamp.
    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * A token is valid if: not revoked AND not expired.
     */
    public boolean isValid() {
        return revokedAt == null && expiresAt.isAfter(LocalDateTime.now());
    }
}
