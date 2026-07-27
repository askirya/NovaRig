# ADR 0001: Manual withdraw before automated Polygon

Date: 2026-07-27
Status: Accepted

## Context

Phase 4 roadmap includes Polygon deposit/withdraw. Hard gates (ledger season, legal, hot-wallet security) are not closed. The product still needs a player-facing withdraw path for ops.

## Decision

Ship **manual withdraw mode** (`chain.yml` `mode: manual`):

1. Player `/withdraw <amount>` debits liquid NOVA from ledger immediately.
2. Fee (5%, Pass 3%) is burned from circulation and tracked in `economy_reserve` for ops visibility.
3. Staff pays the **net** amount off-server (any channel).
4. Staff runs `/novarig withdraw approve <id>` or `reject <id>` (reject refunds gross).
5. No hot wallet keys, no Solidity, no deposit watcher in this mode.

## Consequences

- Game remains fully playable if “chain” is down — queue just waits for humans.
- Double-payout risk is operational (checklist), not cryptographic — approve only after confirmed send.
- Automated mode can replace the settlement step later without changing the request schema.

## Alternatives considered

- Block all withdraw until Polygon — rejected (blocks product learning).
- Automated hot wallet now — rejected (hard gates).
