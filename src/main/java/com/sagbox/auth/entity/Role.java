package com.sagbox.auth.entity;

/**
 * User roles for RBAC (Role-Based Access Control).
 * Stored as strings in the database ("USER", "ADMIN").
 * Checked by Spring Security's @PreAuthorize annotations on controllers.
 */
public enum Role {
    USER,
    ADMIN
}
