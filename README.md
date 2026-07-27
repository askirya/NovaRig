# NovaRig

Космический SkyBlock / economy-сервер Minecraft: астероиды, генераторы, энергия, рынок.  
Внутриигровой токен `$NOVA` (off-chain ledger). On-chain вывод — только после зрелой экономики.

## Документация (читать в этом порядке)

| Документ | Зачем |
|---|---|
| [docs/VISION.md](docs/VISION.md) | Продуктовое видение и pillars |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Зафиксированные решения (P2W, щиты, сплит валют) |
| [docs/ECONOMY.md](docs/ECONOMY.md) | Эмиссия, капы, sink'и, донат |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | Стек и модули |
| [docs/MVP_SPEC.md](docs/MVP_SPEC.md) | Критерии Phase 1 |
| [docs/ROADMAP.md](docs/ROADMAP.md) | Фазы 0→5 |
| [docs/AGENT_PLAYBOOK.md](docs/AGENT_PLAYBOOK.md) | Как реализовывать агенту/разработчику |
| [docs/GLOSSARY.md](docs/GLOSSARY.md) | Термины |

## Текущий статус

**Phase 0 не начат.** В репозитории — план реализации. Следующий шаг: каркас Paper-плагина + ledger (см. Roadmap Phase 0).

## Ключевые отличия от сырого концепта

- Донат **не** даёт `%` к добыче `$NOVA`.
- Валюта разделена на **bound** и **liquid**.
- Рейды — opt-in, не рандомный сбой щита.
- Кабели, корпорации, Polygon — после работающей MVP-петли.

## Лицензия

TBD
