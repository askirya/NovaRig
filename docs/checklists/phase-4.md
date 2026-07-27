# Phase 4 checklist (manual chain)

- [x] `chain.yml` mode=manual (no Polygon deps)
- [x] `/withdraw` queue: debit + fee + pending request
- [x] Admin `/novarig withdraw list|approve|reject` (manual payout)
- [x] `/withdraw deposit` help + admin `/novarig addbal` credit path
- [x] Public `/novarig emit` caps + reserve monitor
- [x] Flyway `V6__phase4.sql`
- [x] ADR `docs/adr/0001-manual-withdraw.md`
- [x] Unit tests for manual withdraw settlement

## Endgame content shipped in same pass

- [x] `gravity_well` + `coolant_cell`
- [x] `auto_drill` (online regolith drip)
- [x] Corp hub `/corp hub` + Dyson sink `/corp dyson`
- [x] Belt soft-wipe cycle (`belt.wipe-hours`)
