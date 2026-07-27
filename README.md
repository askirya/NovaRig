# NovaRig

Космический SkyBlock / economy-сервер Minecraft: астероиды, генераторы, энергия, рынок.  
Внутриигровой токен `$NOVA` (off-chain ledger). On-chain вывод — только после зрелой экономики.

## Статус

**Phase 1.5 — mid-loop** в коде.  
Quantum Collector (топливо), апгрейд Solar, rename/expand sinks, ore regen, Nexus Hub, Chunk Loader, `/novarig inspect`.

## Документация

| Документ | Зачем |
|---|---|
| [docs/VISION.md](docs/VISION.md) | Продуктовое видение и pillars |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Зафиксированные решения |
| [docs/ECONOMY.md](docs/ECONOMY.md) | Эмиссия, капы, sink’и, донат |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Стек и модули |
| [docs/MVP_SPEC.md](docs/MVP_SPEC.md) | Критерии Phase 1 |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Фазы 0→5 |
| [docs/AGENT_PLAYBOOK.md](docs/AGENT_PLAYBOOK.md) | Как реализовывать |
| [docs/GLOSSARY.md](docs/GLOSSARY.md) | Термины |
| [docs/checklists/phase-0.md](docs/checklists/phase-0.md) | Чеклист Phase 0 |

## Требования

- JDK 21+
- Docker (Postgres)
- Paper 1.21.4+ сервер для рантайма плагина

## Быстрый старт (dev)

```bash
# 1) Postgres
docker compose up -d postgres

# 2) Сборка плагина
./gradlew :plugin-core:build
# JAR: plugin-core/build/libs/NovaRig-0.1.0-SNAPSHOT.jar

# 3) Положить JAR в plugins/ Paper-сервера
# 4) Проверить config.yml (jdbc → 127.0.0.1:5432/novarig, user/pass novarig)
# 5) Старт сервера → /novarig ping , /is home , /nova
```

Полезные команды: `/auction`, `/npc`, `/store`, `/is rename`, `/novarig give quantum` (op).

При обновлении с Phase 1 удалите старые `plugins/NovaRig/{economy,generators,islands}.yml`, чтобы подтянуть новые defaults (или смержите вручную).

Без Postgres (только smoke, данные в RAM):

```yaml
# plugins/NovaRig/config.yml
database:
  memory-mode: true
```

## Тесты

```bash
./gradlew test
```

## Ключевые отличия от сырого концепта

- Донат **не** даёт `%` к добыче `$NOVA`.
- Валюта разделена на **bound** (`bNOVA`) и **liquid** (`NOVA`).
- Рейды — opt-in, не рандомный сбой щита.
- Кабели, корпорации, Polygon — после работающей MVP-петли.

## Лицензия

TBD
