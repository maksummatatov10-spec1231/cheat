# EduClient — архитектура

Учебный клиент для **Minecraft 26.3 (Fabric)**. Только безвредные модули: никакого
боевого/движенческого автоматизма. Вдохновлён архитектурой LiquidBounce (GPL-3.0),
но написан с нуля и распространяется под MIT — код LiquidBounce не копировался.

## Структура

```
src/main/java/ru/arena/educlient/
└── EduClient.java              # MOD_ID, логгер, Identifier helper

src/client/java/ru/arena/educlient/client/
├── EduClientClient.java        # entrypoint: модули, бинд меню, HUD, тик
├── module/
│   ├── Module.java             # база: имя, категория, enabled, key, settings
│   ├── HudModule.java          # модуль с элементом HUD (якорь + отступ)
│   ├── ModuleCategory.java     # RENDER / HUD / CLIENT
│   ├── ModuleManager.java      # реестр модулей
│   └── modules/                # сами модули
├── config/
│   ├── Setting.java            # абстрактная настройка
│   ├── BoolSetting.java
│   ├── IntSetting.java         # min/max/step, цикличный
│   └── ClientConfig.java       # config/educlient.json
├── gui/ClickGuiScreen.java     # меню: табы, строки, панель настроек, поиск
└── hud/ModuleHud.java          # watermark, array list, элементы HUD

src/gametest/java/ru/arena/educlient/gametest/
└── EduClientClientGameTest.java  # запускает игру, жмёт Right Shift, снимает скриншоты
```

## Как работает ClickGUI

1. `EduClientClient` регистрирует `KeyMapping` с дефолтом `InputConstants.KEY_RSHIFT`
   (26.3: SDL scancode, тип `KEYBOARD`).
2. Каждый тик `openClickGui.consumeClick()` открывает `ClickGuiScreen`, если игрок в мире
   и не открыт другой экран (`client.gui.screen()`).
3. Экран: вкладки категорий (кнопки), поиск (`EditBox`), строки модулей (`Module: ON/OFF`),
   кнопка `...` — панель настроек выбранного модуля.
4. Настройки цикличные (`BoolSetting`, `IntSetting`), поэтому все контролы — обычные
   ванильные `Button`. Это переживает рефакторы GUI.
5. Любое изменение сохраняется в `config/educlient.json`.

## Как добавить модуль

```java
public class MyModule extends Module {
	private final IntSetting size = register(new IntSetting("size", "Size", 3, 1, 10, 1));

	public MyModule() {
		super("MyModule", "What it does.", ModuleCategory.RENDER);
	}

	@Override
	protected void onEnable() { /* включили */ }

	@Override
	protected void onDisable() { /* обязательно откатить изменения */ }
}
```

и добавить одну строку в `EduClientClient#registerModules`.

HUD-модуль наследуется от `HudModule` и переопределяет
`extract(GuiGraphicsExtractor, DeltaTracker, Minecraft)`, а якорь задаётся в конструкторе
(`TOP_LEFT`, `TOP_RIGHT`, `BOTTOM_LEFT`, `BOTTOM_RIGHT`).

## Границы (образовательная политика)

В проекте **нет** killaura, aimbot, fly, speed, reach, автокликера, ноклипа и прочего,
что даёт преимущество в PvP или обходит серверные проверки. Модули либо рисуют,
либо меняют только локальные настройки клиента (`FullBright` возвращает gamma обратно,
`PlayerESP` работает через ванильный glowing-tag и снимает его при выключении).

## Проверка в реальной игре

```bash
./gradlew runClientGameTest   # нужен дисплей (в CI — Xvfb + Mesa software GL)
```

Гейм-тест: заходит в мир, включает HUD, **нажимает Right Shift**, проверяет, что
открылся `ClickGuiScreen`, и сохраняет скриншоты в
`build/run/clientGameTest/screenshots`. Примеры лежат в `docs/screenshots`.
