# NovaRig — Implementation Roadmap

План для будущей реализации. Каждый Phase имеет входные условия, deliverables и DoD.  
**Не начинать Phase N+1, пока DoD Phase N не закрыт** (кроме параллельного web/design, если не ломает экономику).

---

## Phase 0 — Foundation

**Статус:** реализовано в коде (`plugin-core` 0.1.0-SNAPSHOT).

**Цель:** каркас репо и сервера, на котором можно писать модули.

### Deliverables
- Gradle multi-project: `plugin-core` (+ опционально `plugin-api`)
- Paper plugin.yml, bootstrap, config loader
- PostgreSQL + Flyway: таблицы `players`, `wallets`, `ledger_entries`
- Redis stub (можно optional на старте)
- CI: build + unit tests
- `docs/` актуальны; README с how-to run local

### DoD
- `/novarig ping` отвечает; wallet создаётся при входе; ledger test green

---

## Phase 1 — MVP Loop (см. `MVP_SPEC.md`)

**Статус:** реализовано ядро в `plugin-core` (см. `docs/checklists/phase-1.md`). Hub-карта и soft ore regen — добить в 1.5.

**Цель:** астероид + энергия-радиус + Solar Mk.I + ledger + аукцион + туториал.

### Deliverables
- Island service + hub world templates
- Resource items/blocks + soft regen
- Generator tick pipeline + interference + wear
- Energy radius
- Auction v1 + NPC limiter
- HUD + generator GUI + `/nova`
- Emit caps

### DoD
- Все чеклисты `MVP_SPEC.md`
- Внутренний playtest: 3+ человека, отчёт по туториалу

**Gate в Phase 2:** retention/туториал ок; нет критичных дюпов баланса.

---

## Phase 1.5 — Mid generators & QoL

**Статус:** реализовано в коде (см. `docs/checklists/phase-1.5.md`).

**Цель:** углубить петлю без крипты.

### Deliverables
- `quantum_collector` + расход quartz
- Больше sink'ов (апгрейды Mk.I, rename island за bNOVA)
- Offline emit factor + chunkloader **как gameplay item**, не донат-only
- Улучшенные алерты («Reactor stopped — no fuel»)
- Admin economy inspect

### DoD
- Игрок может жить неделю на mid-loop без админ-интервенций
- Нет дюпа fuel/collect

---

## Phase 2 — Power & Belts

**Статус:** реализовано в коде (см. `docs/checklists/phase-2.md`).

**Цель:** инженерия и риск-контент.

### Deliverables
- Кабели **или** продвинутая энергосхема (одно из двух — кабели предпочтительнее, если есть ресурс)
- Приоритеты отключения при нехватке энергии (GUI вкладка)
- `fusion_reactor` + цепочка isotope → deuterium
- Один public belt (low risk), портал из хаба
- Мягкий PvP-ruleset пояса
- Расширение острова до 7×7 за bNOVA
- 4 биома при создании острова (один выбирается)

### DoD
- Энергодефицит ощущается и решается строительством, не багом
- Пояс фармабелен и не крашит TPS

---

## Phase 3 — Social, Market, Seasons

**Статус:** реализовано в коде (см. `docs/checklists/phase-3.md`).

**Цель:** мета-игра и удержание.

### Deliverables
- Корпорации v1: создание, инвайты, общий склад
- Орбитальная станция-хаб корпорации (бонус **не** к liquid emit; допустим bNOVA craft speed / склад / телепорты)
- Opt-in рейды (`/shield off` + контракт/награда защитнику)
- Auction buy-orders + escrow contracts
- Store + AC: косметика, Pass **без % emit**, автосбор, слоты аукциона
- Первый сезон: новый ресурс/рецепт + emit multiplier (халвинг только в пакете)
- Ивенты: метеоритный дождь (простой)

### DoD
- Pass нельзя использовать для pay-to-earn
- Рейды не ломают новичков с щитом ON
- Сезон запускается конфигом без редеплоя бинарника (по возможности)

---

## Phase 4 — On-chain (optional product)

**Статус:** **manual mode** в коде (см. `docs/checklists/phase-4.md`, ADR 0001). Автоматический Polygon — после hard gates.

**Цель:** депозит/вывод `$NOVA` — сейчас очередь заявок + ручная выплата стаффом; позже hot wallet.

### Preconditions (hard gate) — для *automated* mode
- [ ] Стабильный ledger ≥ 1 полного сезона/месяца внутренней экономики
- [x] Публичные капы и мониторинг эмиссии (`/novarig emit`)
- [ ] Security review hot wallet ops
- [ ] Юр. greenlight на маркетинг
- [x] Резерв и runbook (manual ops + `economy_reserve`)

### Deliverables
- [x] Withdraw queue + fees + cooldown + caps (`/withdraw`, admin approve/reject)
- [x] Deposit path (manual credit via `/novarig addbal`)
- [x] In-game emit / reserve monitor
- [ ] ERC-20 `$NOVA` + deposit watcher (deferred)
- [ ] Automated hot wallet tx (deferred)

### DoD (manual)
- [x] Double-approve blocked by status machine (PENDING → APPROVED|REJECTED)
- [x] Игра полностью играбельна без цепи
- [ ] Automated DoD — после gates

---

## Phase 5 — Endgame fantasy

**Статус:** реализовано ядро + cosmic UI (см. `docs/checklists/phase-5.md`).

Только если Phase 3–4 живы:

- [x] `gravity_well` + coolant
- [x] Автобур на острове
- [x] Soft wipe cycle пояса
- [x] Мега-проект корпорации (Dyson) как сезонный bNOVA-sink
- [x] High-risk belt variant (**Storm Veil**)
- [x] Resource pack item icons + **голографический UX** (hub GUI / gen terminal / HUD)
- [x] Floating ItemDisplay/TextDisplay над машинами в мире
- [x] Built-in HTTP раздача resource pack (`resource-pack.serve`)
- [x] Web-витрина AC (`web/index.html`) — stub без платежей
- [ ] Кастомные block-state модели вместо ванильных блоков (ItemsAdder / Blockbench) — опционально

---

## Порядок работ внутри любой Phase

1. Спека модуля (короткий ADR в `docs/adr/` при спорных решениях)  
2. Схема БД / конфиг  
3. Domain logic + unit tests  
4. Bukkit integration  
5. GUI  
6. Playtest checklist  
7. Обновить docs, если поведение уехало  

## Anti-goals на всех фазах

- «Пока временно +15% Pass»  
- Тихие изменения эмиссии без записи в ECONOMY/конфиг changelog  
- On-chain до капов и ledger audit  
- Фичи «потому что в оригинальном лор-доке было» без Phase-gate  
