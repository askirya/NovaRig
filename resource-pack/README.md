# NovaRig Resource Pack

Оригинальные **индустриальные** иконки предметов (стиль в духе IndustrialCraft / tech mods, **не** ассеты IC2).

## Что даёт

- Кастомные иконки всех NovaRig-предметов в инвентаре / руке / GUI
- Привязка через Paper 1.21.4 `item_model` → `novarig:<item_id>`

## Ограничение

Поставленные в мир блоки (Gold Block, Diamond Block и т.д.) остаются ванильными.  
Кастомные модели стоящих машин потребовали бы отдельный блок-стейт пак / ItemsAdder — пока только item-иконки.

## Сборка zip

```bash
cd resource-pack
zip -r ../server/resource-pack/NovaRig.zip pack.mcmeta pack.png assets README.md
sha1sum ../server/resource-pack/NovaRig.zip
# current: 18f109315d31ed1a278787f2e42c046a137ced0f
```

## Как подключить

### Вариант A — клиент вручную
Скопировать папку `resource-pack/` или zip в `.minecraft/resourcepacks/` и включить в настройках.

### Вариант B — сервер шлёт пак
1. Выложить `NovaRig.zip` на HTTPS (GitHub Release, CDN, свой хост).
2. В `plugins/NovaRig/config.yml`:

```yaml
resource-pack:
  url: "https://example.com/NovaRig.zip"
  sha1: "<sha1 from sha1sum>"
  required: false
  prompt: "NovaRig industrial textures"
```

3. Рестарт / перезайти — клиенту предложат скачать пак.

### Вариант C — `server.properties`
```
resource-pack=https://example.com/NovaRig.zip
resource-pack-sha1=<sha1>
```

## Предметы

`lunar_regolith`, `stellar_quartz`, `isotope_dust`, `parts_basic`, `energy_core`,  
`solar_mk1`, `solar_mk1_plus`, `quantum_collector`, `fusion_reactor`,  
`deuterium_cell`, `dark_matter`, `photon_shard`, `coolant_cell`,  
`gravity_well`, `auto_drill`, `rtg`, `chunk_loader`
