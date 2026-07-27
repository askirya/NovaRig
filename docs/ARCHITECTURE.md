# NovaRig — Architecture Outline

## Стек (рекомендация)

| Слой | Выбор | Почему |
|---|---|---|
| Server | Paper (или Purpur) 1.21.x | Плагины, производительность |
| Plugin API | Java 21, Paper API | Стандарт экосистемы |
| Build | Gradle | |
| DB | PostgreSQL | Ledger, аукцион, аудит |
| Cache / realtime | Redis | сессии, hashrate агрегаты, очереди алертов |
| Migrations | Flyway / Liquibase | |
| Admin site / store | отдельный веб (позже) | AC покупки |
| Chain | Polygon (Phase 4) | низкий gas; не в MVP |

Монорепо:

```
/workspace
  README.md
  docs/
  docker-compose.yml          # Postgres (+ Redis profile full)
  settings.gradle.kts
  plugin-core/                # основной плагин NovaRig (Phase 0+)
  plugin-api/                 # позже
  server/                     # paper templates (позже)
  web/                        # store + dashboard (Phase 3+)
  contracts/                  # Solidity (Phase 4)
```

## Пакеты `plugin-core` (факт Phase 0)

Base package: `com.novarig`

| Package | Статус | Назначение |
|---|---|---|
| `com.novarig` | ✅ | `NovaRigPlugin` entrypoint |
| `com.novarig.bootstrap` | ✅ | `NovaRigConfig`, `Module` |
| `com.novarig.persistence` | ✅ | `Database`, `PostgresWalletRepository`, Flyway |
| `com.novarig.economy` | ✅ | `Currency`, `Wallet`, `LedgerService`, in-memory repo |
| `com.novarig.player` | ✅ | `PlayerJoinListener` → ensure player/wallet |
| `com.novarig.admin` | ✅ | `/novarig` command |
| `com.novarig.island` | ✅ | астероид, shield, expand, machine protection, generator GUI |
| `com.novarig.world` | ✅ | island void world + hub resolve |
| `com.novarig.resource` | ✅ | custom items + recipes |
| `com.novarig.generator` | ✅ | solar_mk1 tick, interference, wear, collect/repair |
| `com.novarig.energy` | ✅ | radius energy cores |
| `com.novarig.auction` | ✅ | listings, buy/sell, NPC exchange |
| `com.novarig.ui` | ✅ | scoreboard HUD |
| `com.novarig.notify` | ✅ | anti-spam system messages |
| `com.novarig.store` | ✅ | `/store` stub (no emit %) |
| `com.novarig.tutorial` | ✅ | 6-step onboarding flags |
| `com.novarig.security` | ⏳ | rate limits |

`Module` interface готов для подключения фич-модулей в Phase 1+.

## Тик генераторов

Не тикать каждый блок каждый tick Minecraft.

Рекомендуемая схема:

1. Генераторы регистрируются в `GeneratorService`.
2. Scheduler: каждые **N секунд** (например 5–10s) батч-процессит активные.
3. Начисление: `delta = rate_per_min * (elapsed/60) * modifiers`.
4. Топливо/износ списываются пропорционально elapsed.
5. Offline: при логине / при chunk load — догон с `offline_emit_factor` и капами.

Идемпотентность: хранить `last_processed_at`; рестарт сервера не должен дублировать начисления.

## Ledger

Таблица `ledger_entries` (append-only):

- `id`, `player_id`, `currency` (`NOVA`|`bNOVA`|`AC`), `amount`, `balance_after`
- `reason` (`GENERATOR_TICK`, `AUCTION_BUY`, `REPAIR`, `WITHDRAW_FEE`, …)
- `ref_type`, `ref_id`, `created_at`

Баланс игрока — материализованная таблица `wallets`, обновляемая в той же транзакции.

**Никогда** не менять баланс без ledger-записи.

## Данные генератора

```
generators:
  id, owner_id, world, x,y,z
  type, tier
  fuel_item, fuel_amount
  coolant_amount
  wear (0..1)
  accumulated_nova, accumulated_bnova
  last_processed_at
  energy_ok (cached)
  status (ACTIVE|DEGRADED|STOPPED)
```

## Конфиги

Всё балансное — в YAML/HOCON, не в коде:

- `generators.yml` — rates, fuel costs, interference
- `economy.yml` — caps, split 70/30, fees
- `islands.yml` — sizes, biome bonuses
- `worlds.yml` — hub/belt names
- `store.yml` — pass perks (без emit %)

## UI

- **HUD:** Sidebar или BossBar + ActionBar (Paper Adventure).
- **Machine GUI:** chest inventory GUI или Packet-based (выбор один на проект и держать).
- Стиль: тёмно-синие названия, моноширинные числа через MiniMessage где возможно.

## Наблюдаемость

- Метрики: tick duration generators, emit/hour, auction volume, errors.
- Админ-команда: `/novarig inspect <player>` — баланс, генераторы, капы.
- Логи ledger export для будущего дашборда.

## Безопасность (с первого дня)

- Rate-limit команд экономики.
- Валидация GUI кликов на сервере (не доверять клиенту).
- Дубли withdraw / double-collect защита (optimistic lock / version).
- Права: `novarig.admin.*` отдельно от игрока.
