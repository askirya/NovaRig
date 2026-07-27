# NovaRig — Agent Playbook

Инструкция для будущего агента (или разработчика), который будет **реализовывать** NovaRig по этим документам.

## Источник истины (приоритет)

1. `docs/DECISIONS.md` — заблокированные дизайн-решения  
2. `docs/MVP_SPEC.md` / текущий Phase в `docs/ROADMAP.md`  
3. `docs/ECONOMY.md` — экономика и капы  
4. `docs/ARCHITECTURE.md` — структура кода  
5. `docs/VISION.md` — зачем продукт  
6. Оригинальный лор/концепт пользователя — **только как inspiration**, не как обязательный backlog  

Если концепт спорит с DECISIONS — побеждают DECISIONS.

## Перед началом кодинга

1. Прочитай VISION + DECISIONS + текущий Phase DoD.  
2. Убедись, на какой ветке работаешь; feature-ветки: `cursor/<name>-2edd`.  
3. Не прыгай через Phase gate.  
4. Любое изменение эмиссии/доната — сначала патч `ECONOMY.md` / `DECISIONS.md`, потом код.

## Правила реализации

- Баланс только в конфигах.  
- Баланс валют только через ledger.  
- Никакого `+emit%` в store/pass.  
- Генераторы: идемпотентный `last_processed_at`.  
- GUI-клики валидировать на сервере.  
- Не тащить Polygon-зависимости в Phase 0–3.  
- После изменения поведения — обновить соответствующий doc в том же PR.

## Чеклист PR

- [ ] Соответствует Phase scope  
- [ ] Тесты на формулу/ledger если трогали экономику  
- [ ] Конфиг-пример обновлён  
- [ ] Docs sync  
- [ ] Нет секретов (keys, hot wallet) в репо  

## Как резать scope под давлением

Порядок жертв (сначала режем это):

1. Визуальный polish / particles  
2. Доп. биомы  
3. Кабели (оставить radius power)  
4. Аукцион buy-orders (оставить sell)  
5. Второй тип генератора  

Никогда не режем: ledger, caps, щит по умолчанию, запрет P2W emit.

## Следующий конкретный шаг

**Phase 0 закрыт по чеклисту.** Дальше — **Phase 1 / MVP** (`docs/MVP_SPEC.md`):

1. Island service + hub world templates  
2. Resource items + soft regen  
3. `solar_mk1` + energy radius + generator tick + interference  
4. Auction v1 + NPC limiter  
5. HUD + generator GUI + `/nova` tabs  

Не включать Polygon / Pass emit% / кабели.
