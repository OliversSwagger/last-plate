-- Last Plate – V008 Listing location (Spec 04 – Food Discovery)
--
-- Adds one nullable PostGIS column holding the confirmed exact collection position of a listing.
-- Existing listings keep NULL: coordinates are never inferred from the city name and are only set
-- from a position the provider confirmed after geocoding the address.
--
-- PostGIS must already be installed in this database (V001 expects it). The statement below does
-- nothing when the extension exists; if it is missing and the migration user cannot create it,
-- this migration fails immediately, which is intended.
CREATE EXTENSION IF NOT EXISTS postgis;

ALTER TABLE food_listings
    ADD COLUMN location geography(Point, 4326);

-- Supports ST_DWithin / distance ordering in the discovery search.
CREATE INDEX idx_food_listings_location
    ON food_listings USING GIST (location);

COMMENT ON COLUMN food_listings.location IS
    'Confirmed exact collection position (longitude/latitude, WGS 84). NULL until a provider confirms a geocoded address. Private: never returned by any API.';
