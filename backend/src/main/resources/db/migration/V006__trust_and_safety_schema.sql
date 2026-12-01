-- Last Plate – V006 Trust and Safety Schema

CREATE TABLE reports (
    id                       UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    reporter_organisation_id UUID         NOT NULL REFERENCES organisations(id),
    reporter_user_id         UUID         NOT NULL REFERENCES users(id),
    target_type              VARCHAR(30)  NOT NULL,
    target_id                UUID,
    subject                  VARCHAR(255) NOT NULL,
    description              TEXT         NOT NULL,
    status                   VARCHAR(30)  NOT NULL DEFAULT 'OPEN',
    resolution_note          TEXT,
    resolved_by_user_id      UUID         REFERENCES users(id),
    created_at               TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at               TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_reports_status ON reports(status);
CREATE INDEX idx_reports_reporter_org ON reports(reporter_organisation_id);

-- Append-only from the application's point of view: no update or delete code paths exist.
CREATE TABLE audit_events (
    id            UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID         REFERENCES users(id),
    action        VARCHAR(100) NOT NULL,
    target_type   VARCHAR(50)  NOT NULL,
    target_id     UUID,
    detail        TEXT,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_events_created_at ON audit_events(created_at DESC);
