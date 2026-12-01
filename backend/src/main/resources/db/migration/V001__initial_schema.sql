-- Last Plate – V001 Initial Schema
-- Establishes the database baseline and confirms PostGIS is available.
--
-- Flyway creates its own flyway_schema_history table automatically.
-- This migration creates a minimal platform_info record as a human-readable
-- confirmation that migrations have run.

CREATE TABLE IF NOT EXISTS platform_info (
    id               SERIAL PRIMARY KEY,
    platform_name    VARCHAR(100) NOT NULL,
    version          VARCHAR(50)  NOT NULL,
    initialized_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO platform_info (platform_name, version)
VALUES ('Last Plate', '1.0.0-SNAPSHOT');

-- Confirm PostGIS extension is active.
-- This statement fails fast if PostGIS is not installed, surfacing the
-- dependency problem before any geographic feature work begins.
-- Enable it first: CREATE EXTENSION IF NOT EXISTS postgis;
SELECT PostGIS_Version();
