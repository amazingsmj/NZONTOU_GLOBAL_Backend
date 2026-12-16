-- =============================================================================
-- NZOUNTOU GLOBAL — Migration Flyway V9 : outbox_db.outbox_events
-- Responsabilité : Relais Transactional Outbox pour la synchronisation CQRS
--                  des 5 pôles (immo, auto, events, travel, ps) vers feed_db
--                  et la distribution vers Redis Streams (P0/P1/P2).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS outbox_db;

DO $$ BEGIN
    CREATE TYPE outbox_db.outbox_status AS ENUM ('PENDING', 'PUBLISHED', 'FAILED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

CREATE TABLE IF NOT EXISTS outbox_db.outbox_events (
    id               UUID                    PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_domain VARCHAR(24)             NOT NULL,
    aggregate_id     UUID                    NOT NULL,
    event_type       VARCHAR(64)             NOT NULL,
    payload_json     TEXT                    NOT NULL,
    status           outbox_db.outbox_status NOT NULL DEFAULT 'PENDING',
    created_at       TIMESTAMPTZ             NOT NULL DEFAULT NOW(),
    published_at     TIMESTAMPTZ             NULL
);

CREATE INDEX IF NOT EXISTS idx_outbox_pending_created
    ON outbox_db.outbox_events (created_at) WHERE status = 'PENDING';
