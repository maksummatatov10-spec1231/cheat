# Дизайн меню: разбор LiquidLauncher и LiquidBounce

Задача была — «полностью проанализировать репозиторий LiquidLauncher, каждую ветку,
каждый файл» и сделать меню как у LiquidBounce. Ниже честный результат разбора и
что из него перенесено в EduClient.

## LiquidLauncher — это лаунчер, меню чита в нём нет

Репозиторий <https://github.com/CCBlueX/LiquidLauncher> — Tauri-приложение на Rust:
окно, аккаунты, скачивание версий, инжектор, маркетплейс. ClickGUI там отсутствует,
потому что меню рисует сам клиент внутри игры.

Ветки (все проверены через GitHub API): `main`, `refactor/workspace`,
`refactor/launcher-endpoints`, `feat/account-manager`, `feat/injector`,
`feat/modloader`, `sciter`, `tauri/v1`.

Структура (сокращённо):

| Путь | Что это |
|---|---|
| `crates/gui/src/{effects,options,runner,webview,translations}.rs` | окно Tauri, эффекты (acrylic/vibrancy), опции |
| `crates/launcher/src/gui/commands/*.rs` | команды: auth, client, data, marketplace, modrinth, updater |
| `crates/liquidbounce/src/*` | запуск клиента, маркетплейс, prelauncher |
| `crates/minecraft/src/*` | скачивание библиотек, ассетов, JRE |
| `ui/src/app.css`, `ui/src/lib/settings/RangeSettingStyles.css` | стили интерфейса (ветки `tauri/v1`, `refactor/workspace`) |

Единственное, что относится к визуалу, — CSS лаунчера: шрифт **Inter**,
акцентный цвет **#4677FF**, скругление 5 px, слайдеры `noUiSlider` с круглым
бегунком 12 px и треком 2 px. Эти токены и взяты за основу (см. ниже).

## LiquidBounce — вот где реальное меню

`src-theme` в <https://github.com/CCBlueX/LiquidBounce> — отдельная тема ClickGUI
(Svelte + SCSS). License: **GPL-3.0**, поэтому код и ассеты не копируются, а
визуальный язык переписан на Java с нуля.

Что разобрано:

- `src-theme/src/colors.scss` — палитра: фон `#000`, текст `#fff`,
  приглушённый `#d3d3d3`, акцент `#4677FF`, панель — чёрный с прозрачностью
  80–90 %, шапка панели 90 % + нижняя граница 2 px акцентом, тело 80 %.
- `src-theme/src/routes/clickgui/Panel.svelte` — панель 250 px, радиус 5 px,
  тень `0 0 10px`, шапка `padding 10px 15px`, перетаскивание за шапку,
  сохранение позиции, скролл внутри панели.
- `Tabs.svelte` — табы сверху в виде «пилюль»: контейнер `border-radius: 999px`,
  активный таб — фон акцента, `transition 0.2s`.
- `Module.svelte` — строка модуля: hover-подсветка, `slide`-анимация раскрытия
  настроек, раскрытое состояние запоминается в localStorage.
- `setting/ColorSetting.svelte` — **inline-пикер** на `@simonwep/pickr`:
  насыщенность/яркость квадратом, отдельная полоса оттенка, превью и палитра.
- `setting/nouislider.scss`, `RangeSettingStyles.css` — слайдер: трек 2 px,
  заливка акцентом, круглый бегунок.

## Что в итоге сделано в EduClient

Всё — оригинальный код на Java поверх `GuiGraphicsExtractor`:

1. **Табы-пилюли** сверху: `ClickGUI` и `HUD Editor`, активный залит акцентом.
2. **Три панели** категорий по 122 px с шапкой, 2 px акцентной линией, телом
   80 % прозрачности, перетаскиванием за шапку и скроллом колесом.
3. **Строки модулей**: подсветка при наведении, акцентная полоса слева у
   включённых, `+/-` для раскрытия, плавная анимация высоты настроек.
4. **Настройки**: переключатели-свитчи, ползунки диапазона в стиле noUiSlider,
   свотч цвета кликабелен.
5. **HSV-пикер** (как pickr): квадрат насыщенность/яркость с курсором, полоса
   оттенка с бегунком, превью, палитра быстрых цветов и hex в шапке.
6. **HUD Editor** — отдельная вкладка со списком активных HUD-элементов.

## Ограничения, найденные на практике

- В 26.3 GUI-сетка 320×240, поэтому панели пришлось ужать (3×122 px + зазоры).
- `takeScreenshot` в gametest снимает кадр после `waitTicks`, а не сразу после
  изменения состояния: анимации нужно несколько тиков.
- CI нельзя копировать `docs/screenshots` в артефакты — иначе публикуются
  старые картинки вместо свежих (исправлено в `build.yml`).
