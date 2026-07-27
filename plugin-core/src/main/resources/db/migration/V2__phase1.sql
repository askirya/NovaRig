-- Phase 1 schema: islands, machines, auction, npc limits

CREATE TABLE IF NOT EXISTS islands (
    player_id       UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    plot_index      INT NOT NULL UNIQUE,
    size_chunks     INT NOT NULL DEFAULT 3,
    biome           VARCHAR(32) NOT NULL DEFAULT 'VOLCANIC',
    shield_on       BOOLEAN NOT NULL DEFAULT TRUE,
    world           VARCHAR(64) NOT NULL,
    center_x        INT NOT NULL,
    center_y        INT NOT NULL DEFAULT 64,
    center_z        INT NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS generators (
    id                  BIGSERIAL PRIMARY KEY,
    owner_id            UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    type_id             VARCHAR(64) NOT NULL,
    world               VARCHAR(64) NOT NULL,
    x                   INT NOT NULL,
    y                   INT NOT NULL,
    z                   INT NOT NULL,
    wear                DOUBLE PRECISION NOT NULL DEFAULT 0,
    accumulated_nova    NUMERIC(28, 8) NOT NULL DEFAULT 0,
    accumulated_bnova   NUMERIC(28, 8) NOT NULL DEFAULT 0,
    last_processed_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    energy_ok           BOOLEAN NOT NULL DEFAULT FALSE,
    status              VARCHAR(16) NOT NULL DEFAULT 'STOPPED',
    UNIQUE (world, x, y, z)
);

CREATE INDEX IF NOT EXISTS idx_generators_owner ON generators (owner_id);

CREATE TABLE IF NOT EXISTS energy_nodes (
    id          BIGSERIAL PRIMARY KEY,
    owner_id    UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    world       VARCHAR(64) NOT NULL,
    x           INT NOT NULL,
    y           INT NOT NULL,
    z           INT NOT NULL,
    output_eu   DOUBLE PRECISION NOT NULL DEFAULT 5,
    radius      DOUBLE PRECISION NOT NULL DEFAULT 16,
    UNIQUE (world, x, y, z)
);

CREATE TABLE IF NOT EXISTS auction_listings (
    id              BIGSERIAL PRIMARY KEY,
    seller_id       UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    item_key        VARCHAR(64) NOT NULL,
    amount          INT NOT NULL CHECK (amount > 0),
    price_nova      NUMERIC(28, 8) NOT NULL CHECK (price_nova > 0),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    active          BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_auction_active ON auction_listings (active, created_at DESC);

CREATE TABLE IF NOT EXISTS npc_exchange_daily (
    player_id   UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    day_utc     DATE NOT NULL,
    amount      INT NOT NULL DEFAULT 0,
    PRIMARY KEY (player_id, day_utc)
);

CREATE TABLE IF NOT EXISTS tutorial_progress (
    player_id   UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    step        INT NOT NULL DEFAULT 0,
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
