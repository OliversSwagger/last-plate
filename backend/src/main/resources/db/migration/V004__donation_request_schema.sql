-- Last Plate – V004 Donation Request Schema

CREATE TYPE request_status AS ENUM (
    'PENDING',
    'APPROVED',
    'REJECTED',
    'CANCELLED',
    'COMPLETED'
);

CREATE TABLE donation_requests (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id              UUID            NOT NULL REFERENCES food_listings(id),
    consumer_organisation_id UUID           NOT NULL REFERENCES organisations(id),
    requested_quantity      INTEGER         NOT NULL CHECK (requested_quantity > 0),
    approved_quantity       INTEGER,
    proposed_arrangement    delivery_arrangement NOT NULL DEFAULT 'COLLECTION',
    notes                   TEXT,
    status                  request_status  NOT NULL DEFAULT 'PENDING',
    rejection_reason        TEXT,
    cancellation_reason     TEXT,
    created_at              TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_donation_requests_listing_id ON donation_requests(listing_id);
CREATE INDEX idx_donation_requests_consumer_org_id ON donation_requests(consumer_organisation_id);
CREATE INDEX idx_donation_requests_status ON donation_requests(status);

-- Prevent duplicate active requests: one PENDING or APPROVED request per consumer per listing
CREATE UNIQUE INDEX idx_donation_requests_active_unique
    ON donation_requests(listing_id, consumer_organisation_id)
    WHERE status IN ('PENDING', 'APPROVED');
