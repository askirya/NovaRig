-- Phase 4: manual withdraw queue + reserve counter

CREATE TABLE IF NOT EXISTS withdraw_requests (
    id              BIGSERIAL PRIMARY KEY,
    player_id       UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    amount_nova     NUMERIC(28, 8) NOT NULL CHECK (amount_nova > 0),
    fee_nova        NUMERIC(28, 8) NOT NULL CHECK (fee_nova >= 0),
    net_nova        NUMERIC(28, 8) NOT NULL CHECK (net_nova > 0),
    status          VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at     TIMESTAMPTZ,
    resolved_by     UUID,
    note            TEXT
);

CREATE INDEX IF NOT EXISTS idx_withdraw_player_status ON withdraw_requests (player_id, status);
CREATE INDEX IF NOT EXISTS idx_withdraw_status_created ON withdraw_requests (status, created_at);

CREATE TABLE IF NOT EXISTS economy_reserve (
    id              INT PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    nova_balance    NUMERIC(28, 8) NOT NULL DEFAULT 0 CHECK (nova_balance >= 0),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO economy_reserve (id, nova_balance)
VALUES (1, 0)
ON CONFLICT (id) DO NOTHING;

CREATE TABLE IF NOT EXISTS auto_drills (
    id              BIGSERIAL PRIMARY KEY,
    owner_id        UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    world           VARCHAR(64) NOT NULL,
    x               INT NOT NULL,
    y               INT NOT NULL,
    z               INT NOT NULL,
    last_tick_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (world, x, y, z)
);
