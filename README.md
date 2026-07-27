# NovaRig

Космический SkyBlock / economy-сервер Minecraft: астероиды, генераторы, энергия, рынок.  
Внутриигровой токен `$NOVA` (off-chain ledger). On-chain вывод — только после зрелой экономики.

## Статус

**Phase 5 — cosmic UI + Storm Veil.**  
Фиолетовый holo-UX (`/nova` hub, gen terminal, HUD/BossBar), high-risk `/belt storm`, resource pack иконок.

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

Полезные команды: `/withdraw`, `/novarig emit`, `/novarig withdraw list`, `/corp hub`, `/belt`.

## Resource pack

Индустриальные иконки предметов (оригинал, стиль tech/IC): папка [`resource-pack/`](resource-pack/) и готовый zip [`server/resource-pack/NovaRig.zip`](server/resource-pack/NovaRig.zip).

Плагин **сам раздаёт** zip по HTTP (`resource-pack.serve: true`, порт `8163`) — внешний CDN не обязателен.  
Для игроков с интернета укажи `resource-pack.public-host: "твой.ip.или.домен"` и открой порт.

Витрина AC: [`web/index.html`](web/index.html) (оплата пока вручную → `/novarig addbal … AC`).

При обновлении удалите старые `plugins/NovaRig/{economy,generators,islands,seasons,chain}.yml`, чтобы подтянуть defaults.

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
- Кабели (опционально), Polygon — после зрелой Phase 3 экономики.

## Лицензия

TBD
