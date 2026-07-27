# NovaRig — Economy Spec

## Принцип

Эмиссия должна быть **предсказуемой, капированной и публично аудируемой**. Игра интересна рынком ресурсов; токен — учёт очков экономики, не «бесплатные деньги».

## Ресурсы (материалы)

| ID | Название | Роль |
|---|---|---|
| `lunar_regolith` | Лунный реголит | Стартовый крафт, дешёвые детали |
| `stellar_quartz` | Звёздный кварц | Топливо квантового коллектора / mid-tier |
| `isotope_dust` | Изотопная пыль | → обогащение → дейтерий / топливные стержни |
| `dark_matter` | Тёмная материя | Endgame крафт (гравитационный колодец) |
| `parts_basic` | Базовые запчасти | Ремонт Mk.I |
| `coolant_cell` | Охладитель | Endgame / реакторы |

Цепочки производства (ориентир):

```
isotope_dust → enrich → deuterium_cell → reactor fuel
regolith + quartz → generator frame → solar_mk1
dark_matter + parts → gravity_well (phase 2+)
```

Цены на аукционе **не** фиксируются сервером (кроме newbie NPC-обменника с лимитом объёма/дня).

## Генераторы (целевые цифры — баланс править конфигом)

| Tier | ID | Базовый выход | Топливо / условие | Фаза |
|---|---|---|---|---|
| 1 | `solar_mk1` | 0.05 liquid-eq/min* | небо / день | MVP |
| 2 | `quantum_collector` | 0.30 /min | stellar_quartz | MVP или Phase 1.5 |
| 3 | `fusion_reactor` | 1.20 /min | deuterium | Phase 2 |
| 4 | `gravity_well` | 5.00 /min | dark_matter + coolant | Phase 2–3 |

\*«liquid-eq» = сумма до сплита bNOVA/NOVA. После сплита 70/30.

### Помехи

```
effective = base * (1 - 0.03)^max(0, same_type_in_radius - 1) * efficiency * energy_factor * wear_factor
```

### Энергия (MVP)

- `solar_cell` / `rtg_block` производят `EU/t` в радиусе.
- Генератор без энергии: `energy_factor → 0`, алерт.

## Капы эмиссии

Обязательные конфиги:

| Кап | Смысл | Старт (черновик) |
|---|---|---|
| `server_emit_cap_per_hour` | Глобальный потолок начислений генераторов | калибровать по онлайну |
| `player_emit_cap_per_hour` | Антиферма на акк | например 3× «идеальный mid setup» |
| `offline_emit_factor` | Множитель офлайн-начислений | 0.25–0.5 + нужен чанклоад |
| `season_emit_multiplier` | Сезонный множитель | 1.0 → 0.8 при халвинге |

При достижении серверного капа: пропорциональное снижение всем активным генераторам **или** очередь (выбрать одну политику и не менять молча).

## Sink'и (стоки)

Без стоков токен мёртв.

| Sink | Валюта | Примеры |
|---|---|---|
| Расширение острова | bNOVA | 3×3 → 4×4 → … → 7×7 |
| Апгрейды генераторов | bNOVA + parts | Mk.I → Mk.I+ |
| Ремонт / запчасти | ресурсы (+ немного bNOVA) | |
| Телепорт в пояс / на рейд | NOVA | малый расход liquid |
| Комиссия аукциона | NOVA | 2–5% с сделки |
| Комиссия вывода | NOVA | 5% (Pass 3%) + gas buffer |
| Сезонные рецепты / косметика bound | bNOVA | |

**Правило:** 10% серверной комиссии аукциона + часть withdraw fee могут идти в резерв / будущий LP — но **не** как единственная защита инфляции.

## Аукцион и контракты

- **MVP:** sell-orders (лот за NOVA), история сделок для среднего прайса 24h.
- **Phase 2:** buy-orders.
- **Phase 3:** escrow-контракты («куплю N ресурса по цене P, депозит в эскроу»).

Newbie NPC: фиксированный курс, **суточный лимит** обмена, чтобы не сломать рынок.

## On-chain (Phase 4+)

**Сейчас (manual):**

```
withdraw: /withdraw <amount> → debit ledger → PENDING → staff pays off-server → /novarig withdraw approve
deposit:  off-site payment → staff /novarig addbal <player> NOVA <amount>
monitor:  /novarig emit
```

Конфиг: `chain.yml` (`mode: manual`). См. ADR `docs/adr/0001-manual-withdraw.md`.

**Позже (automated, после hard gates):**

```
deposit:  wallet → server address → confirmations → credit liquid NOVA ledger
withdraw: /withdraw → queue → hot wallet tx → status
```

Требования до включения:
1. Аудит смарт-контракта (минимально — проверенный ERC-20 + documented ops).
2. Runbook инцидентов (компрометация hot wallet).
3. Публичный дашборд: эмиссия 24h, выводы 24h, резерв.
4. Юр. консультация по модели (не блокирует разработку игры, блокирует маркетинг «earn crypto»).

## QuasarSwap / LP

Идея пула `$NOVA/MATIC` на Quickswap — **после** работающего вывода и понятного спроса.  
Не закладывать «10% всей добычи в LP» как магию стабильности курса: это маркетинговый миф, если эмиссия больше покупок.

## Pass экономика

Подписка 30 дней продаёт **время и стиль**, не хешрейт.

Окупаемость Pass для игрока должна считаться в QoL-часах, не в «+$NOVA/мес».
