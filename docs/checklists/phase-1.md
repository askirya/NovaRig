# Phase 1 MVP checklist (implementation status)

## Мир
- [x] Личный астероид 3×3 при первом входе (`novarig_islands`), щит ON
- [x] Биом VOLCANIC (+ isotope drip / 10 мин)
- [x] `/is home|info|expand`, `/spawn`, `/shield` (status read-only)
- [~] Hub world `novarig_hub` — используется если мир существует, иначе fallback на island world

## Ресурсы
- [x] `lunar_regolith`, `stellar_quartz`, `isotope_dust`, `parts_basic`
- [x] Крафт Energy Core / Solar Mk.I / Parts
- [~] Поверхностные жилы на генерации астероида; медленный regen — Phase 1.5

## Энергия / генераторы
- [x] Energy Core radius power
- [x] `solar_mk1` + sky + energy + wear + interference −3%
- [x] Сплит 70% bNOVA / 30% NOVA, caps, batch tick, `last_processed_at`
- [x] ПКМ GUI: status / collect / repair

## Экономика / рынок
- [x] Ledger + expand sink (bNOVA)
- [x] `/auction` list|sell|buy + fee burn
- [x] `/npc` newbie exchanger + daily limit

## UI
- [x] Scoreboard HUD: NOVA / bNOVA / Hashrate
- [x] `/nova gens|wallet`
- [x] `/store` stub (no emit boosts)
- [x] Tutorial steps + SystemNotify

## Tests
- [x] Interference / tick math / emit caps / auction settlement / ledger
