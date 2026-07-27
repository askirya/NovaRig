# Phase 0 checklist

Использовать как тикеты при старте кодинга.

## Repo / build
- [x] `plugin-core` Gradle Java 21
- [x] Paper API dependency (версия зафиксирована в gradle) — `1.21.4-R0.1-SNAPSHOT`
- [x] `plugin.yml` + main class
- [x] CI workflow: `./gradlew build`

## Persistence
- [x] docker-compose: Postgres (+ Redis optional profile `full`)
- [x] Flyway migrations:
  - [x] `players` (uuid, name, created_at)
  - [x] `wallets` (player_id, nova, bnova, ac)
  - [x] `ledger_entries` (append-only)
- [x] On join: upsert player + wallet

## Runtime
- [x] Config bootstrap `config.yml`
- [x] Command `/novarig ping`
- [x] Command `/novarig bal` (показать нули)
- [x] Service `LedgerService.credit/debit` + tests

## Docs sync
- [x] README: how to run Paper + plugin locally
- [x] ARCHITECTURE: actual package names after scaffold

## Done when
Join → wallet exists → `/novarig bal` works → unit test ledger green → build green.
