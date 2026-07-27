-- Phase 2: energy priority, belt stubs

ALTER TABLE generators
    ADD COLUMN IF NOT EXISTS energy_priority INT NOT NULL DEFAULT 5;

CREATE TABLE IF NOT EXISTS belt_visits (
    player_id   UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    entered_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
