# EduClient (Minecraft 26.3, Fabric)

Учебный клиент-мод для **Minecraft Java Edition 26.3 «Wilderness Bound»** на Fabric.
Цель — показать, как устроен клиент с меню модулей: система модулей, настройки,
HUD и ClickGUI, открываемый **правым Shift**.

> ⚠️ Только для обучения и одиночной игры. Модулей, дающих преимущество в PvP или
> обходящих проверки серверов, здесь нет и не будет (подробнее — в
> [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md#границы-образовательная-политика)).

## Что уже есть

| Категория | Модуль | Что делает |
|---|---|---|
| Combat | **KillAura** | удары по лучшей цели, профили Legit/Neuro/FunTime/HolyWorld, плавное наведение, CPS-окно |
| Combat | **TriggerBot** | удар по сущности под прицелом с задержкой реакции |
| Combat | **ElytraTarget** | удержание камеры на цели в глайде с упреждением |
| Combat | **MaceAura** | смэш булавы по падению с плавным доведением |
| HUD | **FPS** | счётчик кадров |
| HUD | **Coords** | координаты и измерение |
| HUD | **Playtime** | игровой день и тики |
| HUD | **Server** | адрес сервера / Singleplayer |
| Render | **FullBright** | локальная яркость (возвращается при выключении) |
| Render | **FreeCam** | камера отдельно от игрока (для скриншотов) |
| Render | **PlayerESP** | подсветка игроков (ванильный glowing, только клиент) |
| Render | **GlowESP** | цветные обводки сквозь стены: игроки, мобы, животные, предметы; радиус 8–256 блоков; отдельный цвет на каждую категорию |
| Render | **NoBobbing** | отключает покачивание камеры |
| Client | **ClickGUI** | само меню |
| Client | **HUD** | общий выключатель оверлея |
| Client | **Tooltips** | доп. строки в подсказках предметов |

Меню (правый Shift): четыре перетаскиваемых окна (Combat / Render / HUD / Client) **Render / HUD / Client** с
анимацией раскрытия настроек, поиском, скроллом и наведением. Клик по строке
включает модуль, по `>` — раскрывает настройки (`>` переключатели, числа
листаются левым/правым кликом, цвет — палитрой из 13 оттенков). Клик по подписи
клавиши — привязка хоткея. Всё сохраняется в `config/educlient.json`.

> Combat-модули активны только в одиночной игре — подробности и таблица
> профилей в [docs/COMBAT.md](docs/COMBAT.md).

## Скриншоты из игры

Сняты автоматическим гейм-тестом (настоящий клиент 26.3, программный OpenGL):

![HUD](docs/screenshots/0001_educlient-ingame-hud.png)
![ClickGUI](docs/screenshots/0002_educlient-clickgui.png)
![GlowESP settings](docs/screenshots/0003_educlient-glowesp-settings.png)
![FreeCam](docs/screenshots/0004_educlient-freecam.png)

## Сборка

Нужны **Java 25** и интернет для Maven/Fabric.

```bash
./gradlew build            # jar в build/libs
./gradlew runClient        # запустить клиент
./gradlew runClientGameTest # клиент + скриншоты (дисплей или Xvfb)
```

Версии (2026-12-05): Minecraft **26.3**, Loader **0.20.1**, Fabric API
**0.165.0+26.3**, Loom **1.19.3**, Gradle **9.8.2**.

## CI

`.github/workflows/build.yml`:
- `build` — сборка, jar и автоматический GitHub Release (jar + скриншоты);
- `client_gametest` — Xvfb + Mesa software GL, запуск игры, скриншоты;
- `workflow_dispatch` с `task=probe` — декомпиляция 26.3 и отчёт `api-probe.txt`
  (реальные сигнатуры API) в ветку `ci-artifacts`.

## Документация

- [docs/MC-26.3.md](docs/MC-26.3.md) — всё про версию 26.3 и её изменения для моддинга.
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) — устройство проекта и как добавить свой модуль.

Лицензия: MIT.
