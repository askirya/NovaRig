-- NovaRig Phase 0 schema
CREATE TABLE IF NOT EXISTS players (
    uuid            UUID PRIMARY KEY,
    name            VARCHAR(16)  NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS wallets (
    player_id       UUID PRIMARY KEY REFERENCES players (uuid) ON DELETE CASCADE,
    nova            NUMERIC(28, 8) NOT NULL DEFAULT 0 CHECK (nova >= 0),
    bnova           NUMERIC(28, 8) NOT NULL DEFAULT 0 CHECK (bnova >= 0),
    ac              NUMERIC(28, 8) NOT NULL DEFAULT 0 CHECK (ac >= 0),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS ledger_entries (
    id              BIGSERIAL PRIMARY KEY,
    player_id       UUID NOT NULL REFERENCES players (uuid) ON DELETE CASCADE,
    currency        VARCHAR(8) NOT NULL CHECK (currency IN ('NOVA', 'BNOVA', 'AC')),
    amount          NUMERIC(28, 8) NOT NULL,
    balance_after   NUMERIC(28, 8) NOT NULL,
    reason          VARCHAR(64) NOT NULL,
    ref_type        VARCHAR(64),
    ref_id          VARCHAR(128),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_ledger_player_created
    ON ledger_entries (player_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_ledger_reason
    ON ledger_entries (reason);
