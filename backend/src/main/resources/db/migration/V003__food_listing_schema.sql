-- Last Plate – V003 Food Listing Schema

CREATE TYPE food_category AS ENUM (
    'PREPARED_MEALS',
    'FRESH_PRODUCE',
    'BAKERY',
    'DAIRY',
    'MEAT_AND_FISH',
    'DRY_GOODS',
    'BEVERAGES',
    'OTHER'
);

CREATE TYPE listing_status AS ENUM (
    'DRAFT',
    'AVAILABLE',
    'WITHDRAWN',
    'EXPIRED',
    'FULLY_RESERVED'
);

CREATE TYPE delivery_arrangement AS ENUM (
    'COLLECTION',
    'FREE_DELIVERY',
    'PAID_DELIVERY'
);

CREATE TABLE food_listings (
    id                      UUID            PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id         UUID            NOT NULL REFERENCES organisations(id),
    title                   VARCHAR(255)    NOT NULL,
    description             TEXT,
    category                food_category   NOT NULL,
    quantity_available      INTEGER         NOT NULL CHECK (quantity_available >= 0),
    quantity_reserved       INTEGER         NOT NULL DEFAULT 0 CHECK (quantity_reserved >= 0),
    unit_of_measurement     VARCHAR(50)     NOT NULL,
    preparation_date        DATE,
    use_by_date             DATE,
    storage_requirements    TEXT,
    allergens               TEXT,
    collection_deadline     TIMESTAMP       NOT NULL,
    -- Approximate location for public discovery (city/suburb level)
    location_city           VARCHAR(100)    NOT NULL,
    location_country        VARCHAR(100)    NOT NULL DEFAULT 'South Africa',
    -- Exact address – only exposed to approved recipients
    exact_address           TEXT,
    delivery_arrangement    delivery_arrangement NOT NULL DEFAULT 'COLLECTION',
    delivery_fee_rands      NUMERIC(10, 2),
    status                  listing_status  NOT NULL DEFAULT 'DRAFT',
    created_at              TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_food_listings_organisation_id ON food_listings(organisation_id);
CREATE INDEX idx_food_listings_status ON food_listings(status);
CREATE INDEX idx_food_listings_category ON food_listings(category);
CREATE INDEX idx_food_listings_collection_deadline ON food_listings(collection_deadline);
