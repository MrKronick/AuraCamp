# AuraCamp

Campfires that heal, protect and teleport your team. Place a campfire, upgrade it three times, unlock the shop, bind a compass and bring your friends along.

One jar for **Paper, Purpur and other Paper forks, Folia and Spigot**, Minecraft **1.21 to 26.x**.

> **BETA.** The plugin has not been verified on every server and version combination yet. If something breaks, open an issue with your server software, version and the console log.

[Русская версия ниже](#русская-версия)

## Features

- **Three camp levels.** Every placed campfire becomes a camp. Levels 1 and 2 give a potion effect and periodic healing to your team inside the aura. Level 3 unlocks the shop.
- **Team.** Invite players, they accept with `/cp accept`. Invitations expire, members can leave, the owner can remove members even when they are offline.
- **Camp shield.** Protects the fire from enemies. It can only be broken with a shovel or a water bucket, it recovers over time, and your team is notified when it falls. It also protects the fire from explosions, flowing water, dispensers and splash water bottles.
- **Shop (level 3).** Regeneration aura, fire resistance, anti-mob aggro, full immunity, bigger radius (up to 100 blocks) and more member slots.
- **Waypoint compass.** Bind a compass to a level 3 camp and teleport back to it. Cooldown, combat check and a safe landing spot included.
- **PvP aware.** Healing and teleport are blocked while you are in combat with other players (arrows count).
- **Survives restarts.** Camp data is stored in the campfire block itself and restored when the chunk loads.
- **Limits.** Camps per player and per chunk are limited to protect your server from spam.
- **Console banner.** A clean startup summary with the adapter, server version and loaded camps (can be turned off).

### Levels

| Level | Radius | Healing | Members | Shield | Upgrade cost |
| --- | --- | --- | --- | --- | --- |
| 1 | 6 | 1 HP every 4 s + Regeneration I | 3 | none | - |
| 2 | 12 | 1.5 HP every 3 s + Regeneration II | 5 | 3 HP | 16 copper ingots |
| 3 | 18 | 2 HP every 2 s | 8 | 5 HP | 16 amethyst shards |

Everything is configurable. Default shop prices (diamonds): regeneration 5, fire resistance 8, anti-mob aggro 25, full immunity 64, radius tiers 16 / 32 / 64, member tiers 50 / 100.

## Installation

1. Put `AuraCamp-<version>.jar` into `plugins/`.
2. Start the server once, then edit `plugins/AuraCamp/config.yml` if you want.
3. Use `/cp reload` after changes.

Requires the Java version your server software needs (see [Compatibility](#compatibility)). No other plugins are required.

## How to play

1. Place a campfire and light it. Stand within its radius.
2. **Shift + right click** the campfire to open the menu (team members and admins only).
3. Upgrade the camp with the items from the menu. At level 3 the shop and the compass binding appear.
4. Invite friends with `/cp team add <player>`.

## Commands

| Command | Description |
| --- | --- |
| `/cp team [list]` | Show team members (look at a campfire or stand within 5 blocks) |
| `/cp team add <player>` | Invite a player (owner / admin) |
| `/cp team remove <player>` | Remove a member, works for offline players (owner / admin) |
| `/cp team leave` | Leave a camp |
| `/cp accept` / `/cp deny` | Answer an invitation |
| `/cp reload` | Reload config and language files (`auracamp.admin`) |

Aliases: `/auracamp`, `/camp`.

## Permissions

| Permission | Default | Description |
| --- | --- | --- |
| `auracamp.create` | everyone | Placed campfires become aura camps |
| `auracamp.admin` | op | Reload, manage any camp, ignore camp limits |

## Configuration

`config.yml` covers language, console banner, message output (chat / action bar / both), camp limits, combat settings, shield, team, compass, menu distance, level stats and all shop prices. Invalid values are replaced with safe defaults and reported in the console.

Languages: `en_US` and `ru_RU` are included. Put your own `xx_YY.yml` into `plugins/AuraCamp/locales/` and set `language` accordingly. Messages use `<red>`, `<#ff8800>`, `<gradient:a:b>`, `<bold>` style tags and `&` color codes.

## Compatibility

### Servers and Minecraft versions

| Server software | Minecraft | Adapter | Notes |
| --- | --- | --- | --- |
| Paper, Purpur, Pufferfish, Leaf and other Paper forks | 1.21 - 26.x | Paper | Recommended |
| Folia | 1.21 - 26.x, where a Folia build exists | Paper | Regional schedulers |
| Spigot | 1.21 - 26.x | Spigot | Menus, particles and tasks run on the main thread |
| CraftBukkit / Bukkit without Spigot API | 1.21 - 26.x | Spigot | Best effort: the action bar falls back to chat |
| Hybrid servers (Mohist, Arclight, ...) | - | - | Not supported |
| Minecraft older than 1.21 | - | - | Not supported |

The `Adapter` row in the startup banner tells you which adapter was selected. If the Paper adapter cannot load on a Paper-based server, the plugin falls back to the Spigot adapter. On Folia there is no fallback, and the plugin disables itself with a message in the console.

### Java

| Minecraft | Java |
| --- | --- |
| 1.21.x | 21 or newer |
| 26.x | The version your server software requires (newer Paper builds need Java 25) |

The plugin is compiled for Java 21, so it runs on every newer Java as well.

### Other plugins

- **No dependencies.** No other plugin is required.
- **Protection plugins** (WorldGuard, GriefPrevention and similar): AuraCamp respects events they cancel. Campfires placed in a denied area do not become camps, and clicks denied by a protection plugin do not open the menu.
- **Permission plugins** (LuckPerms and similar): standard permission nodes, see [Permissions](#permissions).
- **Not tested:** Bedrock players through Geyser / Floodgate.

### Message formatting

Language files support these tags: the 16 color names (`<red>`, `<gold>`, ...), `<#rrggbb>`, `<color:#rrggbb>`, `<gradient:a:b[:c]>`, `<bold>`, `<italic>`, `<underlined>`, `<strikethrough>`, `<obfuscated>`, `<reset>`, closing tags and the `&` color codes. Placeholders are written as `%name%`.

Other MiniMessage tags (`<click>`, `<hover>`, `<rainbow>`, `<newline>`, ...) are **not** supported and appear as plain text. Use `\<` to write a literal `<`.

### What is verified

The project builds against the Spigot API and the Paper API 1.21. The behaviour on every server type and version has not been checked yet (BETA), so please report problems with your server software, version and console log.

## Upgrading from earlier builds

1. **Back up your world**, then replace the old jar.
2. **Camps** created by earlier builds are picked up automatically and receive a unique id on first load.
3. **Compasses** bound by earlier builds stop working. Bind them again in the camp menu.
4. **`config.yml`** keeps working: keys that are missing use their defaults. To get the new commented file, rename the old one and let the plugin generate a new config. Removed keys (`use-resource-pack`, `levels.3.allow-compass-bind`) are ignored.
5. **Language files**: delete `plugins/AuraCamp/locales/` so the updated texts are generated. Missing keys in your own files fall back to the bundled English text.

## Building

```
gradle build
```

The plugin is `build/libs/AuraCamp-<version>.jar` in the **root** `AuraCamp/` folder. The jars inside `core/`, `platform-spigot/` and `platform-paper/` are only parts of the plugin, do not upload them. A JDK 21 or newer and a recent Gradle are required. Layout:

```
core/             plugin logic (Spigot API 1.21 only)
platform-spigot/  adapter for Spigot-like servers
platform-paper/   adapter for Paper-like servers and Folia
```

## Known limitations

- The per-player camp limit counts camps in loaded chunks only. The per-chunk limit is exact.
- Combat tag is set by direct hits and projectiles. Splash potions, TNT and fire do not tag players.
- The menu and the compass work for camps in loaded chunks. The compass loads the target chunk before checking access.
- Only the formatting tags listed above are supported in language files.

## Support

Found a bug or have an idea? Open an issue: https://github.com/MrKronick/AuraCamp/issues

Made by **MrKronick**.

---

# Русская версия

Костры, которые лечат, защищают и телепортируют вашу команду. Поставьте костёр, прокачайте его трижды, откройте магазин, привяжите компас и зовите друзей.

Один jar для **Paper, Purpur и других форков Paper, Folia и Spigot**, Minecraft **1.21 – 26.x**.

> **БЕТА.** Плагин пока не проверен на всех сочетаниях ядер и версий. Если что-то сломалось, создайте issue с названием ядра, версией и логом консоли.

## Возможности

- **Три уровня лагеря.** Каждый поставленный костёр становится лагерем. На уровнях 1 и 2 команда внутри ауры получает эффект и лечение. Уровень 3 открывает магазин.
- **Команда.** Приглашение принимается через `/cp accept`. Приглашения истекают, участники могут выйти, владелец может удалить участника, даже если он не в сети.
- **Щит лагеря.** Защищает огонь от врагов. Сломать его можно только лопатой или ведром воды, он восстанавливается со временем, а команда получает уведомление, когда щит пробит. Защищает огонь и от взрывов, текущей воды, раздатчиков и брызг воды.
- **Магазин (уровень 3).** Аура регенерации, огнестойкость, защита от агрессии мобов, полный иммунитет, радиус до 100 блоков и дополнительные места в команде.
- **Компас-маяк.** Привяжите компас к лагерю 3 уровня и возвращайтесь к нему телепортом. Есть перезарядка, проверка боя и безопасная точка приземления.
- **PvP.** Лечение и телепорт блокируются, пока вы в бою с другими игроками (стрелы тоже считаются).
- **Переживает перезапуски.** Данные хранятся в самом блоке костра и восстанавливаются при загрузке чанка.
- **Лимиты.** Количество лагерей на игрока и на чанк ограничено, чтобы защитить сервер от спама.
- **Баннер в консоли.** Аккуратная сводка при запуске: адаптер, версия сервера, число загруженных лагерей (можно отключить).

### Уровни

| Уровень | Радиус | Лечение | Участники | Щит | Цена улучшения |
| --- | --- | --- | --- | --- | --- |
| 1 | 6 | 1 HP раз в 4 с + Регенерация I | 3 | нет | - |
| 2 | 12 | 1,5 HP раз в 3 с + Регенерация II | 5 | 3 HP | 16 медных слитков |
| 3 | 18 | 2 HP раз в 2 с | 8 | 5 HP | 16 осколков аметиста |

Всё настраивается. Цены магазина по умолчанию (в алмазах): регенерация 5, огнестойкость 8, защита от мобов 25, полный иммунитет 64, радиус 16 / 32 / 64, участники 50 / 100.

## Установка

1. Положите `AuraCamp-<версия>.jar` в папку `plugins/`.
2. Запустите сервер один раз, затем при желании отредактируйте `plugins/AuraCamp/config.yml`.
3. После изменений используйте `/cp reload`.

Нужна та версия Java, которой требует ваше ядро (см. [Совместимость](#совместимость)). Другие плагины не нужны.

## Как играть

1. Поставьте костёр и зажгите его. Встаньте в радиус.
2. **Shift + ПКМ** по костру открывает меню (только участники команды и админы).
3. Улучшайте лагерь предметами из меню. На 3 уровне появятся магазин и привязка компаса.
4. Приглашайте друзей: `/cp team add <игрок>`.

## Команды и права

Команды и права те же, что в английской части выше. Алиасы: `/auracamp`, `/camp`. Права: `auracamp.create` (по умолчанию у всех), `auracamp.admin` (по умолчанию у операторов).

## Настройка

В `config.yml` настраиваются язык, баннер, способ вывода сообщений (чат / action bar / оба), лимиты лагерей, бой, щит, команда, компас, дистанция меню, параметры уровней и все цены магазина. Некорректные значения заменяются безопасными и выводятся в консоль.

Языки: встроены `en_US` и `ru_RU`. Свой файл `xx_YY.yml` положите в `plugins/AuraCamp/locales/` и укажите его в `language`.

## Совместимость

### Ядра и версии Minecraft

| Ядро | Minecraft | Адаптер | Примечания |
| --- | --- | --- | --- |
| Paper, Purpur, Pufferfish, Leaf и другие форки Paper | 1.21 - 26.x | Paper | Рекомендуется |
| Folia | 1.21 - 26.x, где есть сборка Folia | Paper | Региональные планировщики |
| Spigot | 1.21 - 26.x | Spigot | Меню, частицы и задачи работают в основном потоке |
| CraftBukkit / Bukkit без Spigot API | 1.21 - 26.x | Spigot | По возможности: ActionBar заменяется сообщением в чат |
| Гибриды (Mohist, Arclight и подобные) | - | - | Не поддерживаются |
| Minecraft старше 1.21 | - | - | Не поддерживается |

Строка `Adapter` в баннере консоли показывает выбранный адаптер. Если на ядре семейства Paper адаптер Paper не загрузился, плагин переключается на адаптер Spigot. На Folia запасного варианта нет: плагин отключится и напишет причину в консоль.

### Java

| Minecraft | Java |
| --- | --- |
| 1.21.x | 21 или новее |
| 26.x | Та версия, которой требует ваше ядро (новые сборки Paper требуют Java 25) |

Плагин собран под Java 21, поэтому работает и на всех более новых версиях Java.

### Другие плагины

- **Без зависимостей.** Никакие другие плагины не нужны.
- **Плагины защиты** (WorldGuard, GriefPrevention и подобные): AuraCamp учитывает события, которые они отменяют. Костры в запрещённой зоне не становятся лагерями, а клики, запрещённые приватом, не открывают меню.
- **Плагины прав** (LuckPerms и подобные): используются обычные права, см. раздел «Права».
- **Не проверялось:** игроки Bedrock через Geyser / Floodgate.

### Форматирование сообщений

В файлах языков работают теги: 16 названий цветов (`<red>`, `<gold>` и т. д.), `<#rrggbb>`, `<color:#rrggbb>`, `<gradient:a:b[:c]>`, `<bold>`, `<italic>`, `<underlined>`, `<strikethrough>`, `<obfuscated>`, `<reset>`, закрывающие теги и коды `&`. Подстановки пишутся как `%name%`.

Остальные теги MiniMessage (`<click>`, `<hover>`, `<rainbow>`, `<newline>` и др.) **не поддерживаются** и выводятся обычным текстом. Чтобы написать символ `<`, используйте `\<`.

### Что проверено

Проект собирается против Spigot API и Paper API 1.21. Работа на каждом типе ядра и каждой версии пока не проверена (БЕТА), поэтому сообщайте о проблемах с указанием ядра, версии и лога консоли.

## Обновление со старых сборок

1. **Сделайте резервную копию мира**, затем замените старый jar.
2. **Лагеря**, созданные старыми сборками, подхватываются автоматически и получают уникальный id при первой загрузке.
3. **Компасы**, привязанные в старых сборках, перестают работать. Привяжите их заново в меню лагеря.
4. **`config.yml`** продолжает работать: недостающие ключи берут значения по умолчанию. Чтобы получить новый файл с комментариями, переименуйте старый и дайте плагину создать новый конфиг. Удалённые ключи (`use-resource-pack`, `levels.3.allow-compass-bind`) игнорируются.
5. **Языковые файлы:** удалите папку `plugins/AuraCamp/locales/`, чтобы создались обновлённые тексты. Недостающие ключи в ваших файлах берутся из встроенного английского текста.

## Сборка

```
gradle build
```

Плагин лежит в `build/libs/AuraCamp-<версия>.jar` в **корневой** папке `AuraCamp/`. Jar-файлы внутри `core/`, `platform-spigot/` и `platform-paper/` это только части плагина, их загружать не нужно. Нужны JDK 21 или новее и свежий Gradle.

## Поддержка

Нашли ошибку или есть идея? Создайте issue: https://github.com/MrKronick/AuraCamp/issues

Автор: **MrKronick**.
