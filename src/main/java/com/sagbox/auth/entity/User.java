package com.sagbox.auth.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Maps to the "users" table in sagbox_auth schema.
 *
 * @Entity    — tells JPA this class represents a database table
 * @Table     — specifies the table name and schema
 * @Id        — marks the primary key field
 * @Column    — customizes column mapping (name, constraints)
 * @OneToMany — one user has many refresh tokens (1:N relationship)
 *
 * Lombok annotations reduce boilerplate:
 * @Getter/@Setter — generates getters/setters for all fields
 * @NoArgsConstructor — generates empty constructor (required by JPA)
 * @AllArgsConstructor — generates constructor with all fields
 * @Builder — generates a builder pattern (User.builder().email("...").build())
 */
@Entity
@Table(name = "users", schema = "sagbox_auth")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID) // Auto-generate UUID on insert
    private String id;

    @Column(unique = true, nullable = false)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    private String name;

    @Enumerated(EnumType.STRING) // Store enum as string ("USER") not number (0)
    @Column(nullable = false)
    @Builder.Default
    private Role role = Role.USER;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    // One user can have many refresh tokens (one per device/session).
    // CascadeType.ALL — when you delete a user, delete all their tokens too.
    // orphanRemoval — if a token is removed from this list, delete it from DB.
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<RefreshToken> refreshTokens = new ArrayList<>();

    // @PrePersist runs before INSERT — sets timestamps automatically.
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    // @PreUpdate runs before UPDATE — updates the timestamp automatically.
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
