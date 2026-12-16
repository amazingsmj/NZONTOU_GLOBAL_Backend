-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : iam-service
-- Schéma isolé : iam_db (2 tables, 2 ENUMs)
-- Responsabilité : Utilisateurs (Acheteurs OTP, Partenaires, Admins),
--                  2FA TOTP chiffrée AES-256-GCM, rotation des sessions JWT.
-- Note : Les codes OTP WhatsApp et compteurs anti-bruteforce sont stockés
--        exclusivement dans Redis (TTL 5 min / scripts Lua atomiques).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS iam_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (iam_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE iam_db.user_role AS ENUM ('BUYER', 'PARTNER', 'ADMIN', 'SUPER_ADMIN');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE iam_db.auth_surface AS ENUM ('MOBILE', 'WEB_PUBLIC', 'BACKOFFICE');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : iam_db.users (12 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iam_db.users (
    id                   UUID             PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_e164           VARCHAR(20)      NOT NULL UNIQUE CHECK (phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    full_name            VARCHAR(120)     NOT NULL,
    org_name             VARCHAR(120)     NULL,
    role                 iam_db.user_role NOT NULL DEFAULT 'BUYER',
    city                 VARCHAR(60)      NOT NULL DEFAULT 'Yaoundé',
    password_hash        VARCHAR(255)     NULL,
    totp_secret_enc      TEXT             NULL,
    is_verified          BOOLEAN          NOT NULL DEFAULT FALSE,
    is_partner_certified BOOLEAN          NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN          NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_iam_users_role_active
    ON iam_db.users (role, is_active);

-- -----------------------------------------------------------------------------
-- 3. Table : iam_db.user_sessions (7 colonnes — rotation Refresh Token)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS iam_db.user_sessions (
    id                 UUID                PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id            UUID                NOT NULL REFERENCES iam_db.users(id) ON DELETE CASCADE,
    family_id          UUID                NOT NULL,
    refresh_token_hash CHAR(64)            NOT NULL UNIQUE,
    surface            iam_db.auth_surface NOT NULL,
    expires_at         TIMESTAMPTZ         NOT NULL,
    revoked_at         TIMESTAMPTZ         NULL
);

CREATE INDEX IF NOT EXISTS idx_iam_sessions_user_family
    ON iam_db.user_sessions (user_id, family_id) WHERE revoked_at IS NULL;

