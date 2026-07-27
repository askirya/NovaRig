-- Phase 3: corporations, buy orders, pass, raids

CREATE TABLE IF NOT EXISTS corporations (
    id              BIGSERIAL PRIMARY KEY,
    name            VARCHAR(24) NOT NULL UNIQUE,
    tag             VARCHAR(6) NOT NULL UNIQUE,
    owner_id        UUID NOT NULL REFERENCES players (uuid),
    bank_bnova      NUMERIC(28, 8) NOT NULL DEFAULT 0 CHECK (bank_bnova >= 0),
    level           INT NOT NULL DEFAULT 1,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS corporation_members (
    corp_id         BIGINT NOT NULL REFERENCES corporations (id) ON DELETE CASCADE,
    player_id       UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    role            VARCHAR(16) NOT NULL DEFAULT 'MEMBER',
    joined_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (player_id)
);

CREATE TABLE IF NOT EXISTS corporation_warehouse (
    corp_id         BIGINT NOT NULL REFERENCES corporations (id) ON DELETE CASCADE,
    item_key        VARCHAR(64) NOT NULL,
    amount          INT NOT NULL CHECK (amount >= 0),
    PRIMARY KEY (corp_id, item_key)
);

CREATE TABLE IF NOT EXISTS auction_buy_orders (
    id              BIGSERIAL PRIMARY KEY,
    buyer_id        UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    item_key        VARCHAR(64) NOT NULL,
    amount          INT NOT NULL CHECK (amount > 0),
    price_per_unit  NUMERIC(28, 8) NOT NULL CHECK (price_per_unit > 0),
    escrow_nova     NUMERIC(28, 8) NOT NULL CHECK (escrow_nova > 0),
    filled          INT NOT NULL DEFAULT 0,
    active          BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_buy_orders_active ON auction_buy_orders (active, item_key);

CREATE TABLE IF NOT EXISTS player_pass (
    player_id       UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    active_until    TIMESTAMPTZ NOT NULL,
    autoscollect    BOOLEAN NOT NULL DEFAULT TRUE,
    extra_ah_slots  INT NOT NULL DEFAULT 5,
    hud_frame       VARCHAR(32) NOT NULL DEFAULT 'violet'
);

CREATE TABLE IF NOT EXISTS raid_cooldowns (
    attacker_id     UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    defender_id     UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    last_raid_at    TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (attacker_id, defender_id)
);
