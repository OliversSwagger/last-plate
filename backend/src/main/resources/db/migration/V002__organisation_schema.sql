-- Last Plate – V002 Organisation Schema
-- Creates the user, organisation, membership, verification and audit tables.

-- ── Users ─────────────────────────────────────────────────────────────────
CREATE TABLE users (
    id               UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    cognito_subject  VARCHAR(255) NOT NULL UNIQUE,
    email            VARCHAR(255) NOT NULL UNIQUE,
    display_name     VARCHAR(255),
    is_admin         BOOLEAN     NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Organisation enums ────────────────────────────────────────────────────
CREATE TYPE organisation_platform_role AS ENUM (
    'SERVICE_PROVIDER',
    'SERVICE_CONSUMER'
);

CREATE TYPE organisation_status AS ENUM (
    'PENDING_VERIFICATION',
    'PENDING_REVIEW',
    'APPROVED',
    'MORE_INFO_REQUIRED',
    'REJECTED',
    'SUSPENDED'
);

-- ── Organisations ─────────────────────────────────────────────────────────
CREATE TABLE organisations (
    id              UUID                        PRIMARY KEY DEFAULT gen_random_uuid(),
    name            VARCHAR(255)                NOT NULL,
    description     TEXT,
    platform_role   organisation_platform_role  NOT NULL,
    status          organisation_status         NOT NULL DEFAULT 'PENDING_VERIFICATION',
    contact_email   VARCHAR(255)                NOT NULL,
    contact_phone   VARCHAR(50),
    address_line1   VARCHAR(255),
    address_line2   VARCHAR(255),
    city            VARCHAR(100),
    country         VARCHAR(100),
    created_at      TIMESTAMP                   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP                   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Organisation Members ──────────────────────────────────────────────────
-- MVP constraint: one organisation per user (UNIQUE on user_id)
CREATE TABLE organisation_members (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id         UUID        NOT NULL REFERENCES users(id),
    organisation_id UUID        NOT NULL REFERENCES organisations(id),
    role            VARCHAR(50) NOT NULL DEFAULT 'OWNER',
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id)
);

-- ── Organisation Verification ─────────────────────────────────────────────
CREATE TABLE organisation_verification (
    id                      UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id         UUID        NOT NULL REFERENCES organisations(id) UNIQUE,
    organisation_category   VARCHAR(100),
    registration_number     VARCHAR(100),
    primary_contact_name    VARCHAR(255) NOT NULL,
    activities_description  TEXT        NOT NULL,
    submitted_at            TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Organisation Audit Log ────────────────────────────────────────────────
CREATE TABLE organisation_audit_log (
    id              UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id UUID        NOT NULL REFERENCES organisations(id),
    actor_user_id   UUID        REFERENCES users(id),
    action          VARCHAR(100) NOT NULL,
    reason          TEXT,
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ── Indexes ───────────────────────────────────────────────────────────────
CREATE INDEX idx_users_cognito_subject ON users(cognito_subject);
CREATE INDEX idx_organisation_members_user_id ON organisation_members(user_id);
CREATE INDEX idx_organisation_members_organisation_id ON organisation_members(organisation_id);
CREATE INDEX idx_organisations_status ON organisations(status);
CREATE INDEX idx_audit_log_organisation_id ON organisation_audit_log(organisation_id);
