# Phase 0 checklist

Использовать как тикеты при старте кодинга.

## Repo / build
- [ ] `plugin-core` Gradle Java 21
- [ ] Paper API dependency (версия зафиксирована в gradle)
- [ ] `plugin.yml` + main class
- [ ] CI workflow: `./gradlew build`

## Persistence
- [ ] docker-compose: Postgres (+ Redis optional)
- [ ] Flyway migrations:
  - [ ] `players` (uuid, name, created_at)
  - [ ] `wallets` (player_id, nova, bnova, ac)
  - [ ] `ledger_entries` (append-only)
- [ ] On join: upsert player + wallet

## Runtime
- [ ] Config bootstrap `config.yml`
- [ ] Command `/novarig ping`
- [ ] Command `/novarig bal` (показать нули)
- [ ] Service `LedgerService.credit/debit` + tests

## Docs sync
- [ ] README: how to run Paper + plugin locally
- [ ] ARCHITECTURE: actual package names after scaffold

## Done when
Join → wallet exists → `/novarig bal` works → unit test ledger green → build green.
