-- V1__create_auth_tables.sql
-- Flyway naming convention: V{version}__{description}.sql
-- The double underscore __ separates version from description.
-- Flyway runs these in version order (V1, V2, V3...) and never re-runs them.

CREATE TABLE IF NOT EXISTS sagbox_auth.users (
    id            VARCHAR(36)  PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    name          VARCHAR(255),
    role          VARCHAR(20)  NOT NULL DEFAULT 'USER',
    is_verified   BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sagbox_auth.refresh_tokens (
    id         VARCHAR(36)  PRIMARY KEY,
    token      VARCHAR(255) NOT NULL UNIQUE,
    user_id    VARCHAR(36)  NOT NULL REFERENCES sagbox_auth.users(id) ON DELETE CASCADE,
    expires_at TIMESTAMP    NOT NULL,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Indexes speed up queries on frequently searched columns.
-- Without these, PostgreSQL would scan every row (slow on large tables).
CREATE INDEX idx_users_email ON sagbox_auth.users(email);
CREATE INDEX idx_refresh_tokens_token ON sagbox_auth.refresh_tokens(token);
CREATE INDEX idx_refresh_tokens_user_id ON sagbox_auth.refresh_tokens(user_id);
