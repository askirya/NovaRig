-- Phase 1.5: fuel, island names, chunk loaders, tutorial persist

ALTER TABLE generators
    ADD COLUMN IF NOT EXISTS fuel_amount INT NOT NULL DEFAULT 0;

ALTER TABLE islands
    ADD COLUMN IF NOT EXISTS display_name VARCHAR(32);

CREATE TABLE IF NOT EXISTS chunk_loaders (
    id          BIGSERIAL PRIMARY KEY,
    owner_id    UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    world       VARCHAR(64) NOT NULL,
    x           INT NOT NULL,
    y           INT NOT NULL,
    z           INT NOT NULL,
    UNIQUE (world, x, y, z)
);

CREATE TABLE IF NOT EXISTS tutorial_progress (
    player_id   UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    step        INT NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
