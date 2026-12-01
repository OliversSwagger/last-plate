-- Last Plate – V005 Handover Schema

CREATE TYPE handover_status AS ENUM (
    'PENDING_FEE_ACCEPTANCE',
    'PENDING_PROVIDER_CONFIRMATION',
    'PENDING_CONSUMER_CONFIRMATION',
    'COMPLETED',
    'DISCREPANCY'
);

CREATE TABLE handovers (
    id                              UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    donation_request_id             UUID            NOT NULL UNIQUE REFERENCES donation_requests(id),
    listing_id                      UUID            NOT NULL REFERENCES food_listings(id),
    provider_organisation_id        UUID            NOT NULL REFERENCES organisations(id),
    consumer_organisation_id        UUID            NOT NULL REFERENCES organisations(id),
    agreed_arrangement              delivery_arrangement NOT NULL,
    agreed_delivery_fee_rands       NUMERIC(10, 2),
    fee_accepted_at                 TIMESTAMP,
    -- Provider confirmation
    actual_quantity_handed_over     INTEGER,
    provider_confirmed_at           TIMESTAMP,
    provider_notes                  TEXT,
    -- Consumer confirmation
    actual_quantity_received        INTEGER,
    consumer_confirmed_at           TIMESTAMP,
    consumer_notes                  TEXT,
    -- Outcome
    status                          handover_status NOT NULL DEFAULT 'PENDING_PROVIDER_CONFIRMATION',
    discrepancy_note                TEXT,
    completed_at                    TIMESTAMP,
    created_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at                      TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_handovers_donation_request_id ON handovers(donation_request_id);
CREATE INDEX idx_handovers_provider_org_id ON handovers(provider_organisation_id);
CREATE INDEX idx_handovers_consumer_org_id ON handovers(consumer_organisation_id);
CREATE INDEX idx_handovers_status ON handovers(status);
