-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : ps-service (P.S. / DYNZ Services)
-- Schéma isolé : ps_db (2 tables, 2 ENUMs)
-- Responsabilité : Offres de prestations professionnelles (Formalisation
--                  d'entreprise 175 000 FCFA, Design/Branding, Artisans,
--                  Conseil B2B) & options complémentaires configurables.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS ps_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (ps_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE ps_db.service_category AS ENUM (
        'COMPANY_FORMATION', 'DESIGN_BRANDING', 'ARTISAN', 'B2B_CONSULTING', 'OTHER'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE ps_db.offer_status AS ENUM (
        'PENDING', 'ACTIVE', 'PAUSED', 'ARCHIVED', 'REJECTED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : ps_db.service_packages (12 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ps_db.service_packages (
    id              UUID                   PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code        VARCHAR(24)            NOT NULL UNIQUE,
    owner_user_id   UUID                   NOT NULL, -- ID logique iam_db.users
    category        ps_db.service_category NOT NULL,
    title           VARCHAR(180)           NOT NULL,
    description     TEXT                   NOT NULL,
    deliverables    TEXT                   NOT NULL,
    base_price_fcfa BIGINT                 NULL,
    delivery_days   SMALLINT               NULL,
    city            VARCHAR(60)            NOT NULL DEFAULT 'Yaoundé',
    status          ps_db.offer_status     NOT NULL DEFAULT 'PENDING',
    updated_at      TIMESTAMPTZ            NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ps_status_category
    ON ps_db.service_packages (status, category);

-- -----------------------------------------------------------------------------
-- 3. Table : ps_db.service_options (5 colonnes — options devis instantané)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ps_db.service_options (
    id               UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    package_id       UUID         NOT NULL REFERENCES ps_db.service_packages(id) ON DELETE CASCADE,
    label            VARCHAR(120) NOT NULL,
    extra_price_fcfa BIGINT       NOT NULL,
    is_mandatory     BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX IF NOT EXISTS idx_ps_options_package
    ON ps_db.service_options (package_id);

