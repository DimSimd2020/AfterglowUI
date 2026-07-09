# AfterglowUI — создание кастомного экрана контейнера

Этот документ показывает, как с нуля собрать экран любого механизма на движке
AfterglowUI. В качестве примера — условный **металлоформовочный механизм**:

```
        ┌──────────────────── Рамка машины ────────────────────┐
        │  ▌выход      ┌──────────────┐ ┌─┐         ▐вход      │
   E    │  ▌ 12 слотов │ прогресс-бар │ │⚙│ кнопка  ▐ 12 слотов│   E
   ▲    │  ▌ (4×3)     └──────────────┘ └─┘ 3-сост. ▐ (4×3)    │   ▲  ← два
   │ ◄─ │  ▌                                        ▐          │ ─►│    бара
   ║    │  ▌                  ┌──┬──┬──┬──┐                     │   ║    энергии
   ║    │  ▌                  │▣ │▣ │▣ │▣ │  4 апгрейда         │   ║   (синхронные)
        └────────────────────┴──┴──┴──┴──┴─────────────────────┘
                       ┌──────────────────────┐
                       │   Инвентарь игрока    │
                       └──────────────────────┘
```

Слоты-машины в контейнере (`0..N`): **выход 0..11**, **вход 12..23**,
**апгрейды 24..27**; дальше идут 36 слотов игрока (последний блок). Энергия и
прогресс — это просто числа из вашего `TileEntity`.

---

## 1. Идея движка в двух абзацах

Экран — это **дерево виджетов**, которое вы возвращаете один раз из
`buildRoot()`. Движок сам делает measure → layout → draw каждый кадр. Вы не
пишете координаты руками: раскладку держат контейнеры (`Column`, `Row`, `Box`)
и `Modifier` (padding / offset / align / size).

Слоты — особый виджет `SlotWidget`: он рисует только **фон** ячейки, а сам
предмет, ховер и клики остаются на ванильном `GuiContainer` (движок лишь
сообщает ему, куда он положил слот). Поэтому сеть/шифт-клик/дюп-защита работают
без вашего участия — вы переиспользуете ванильный (или свой) `Container`.

Живые значения (энергия, прогресс) рисуются прямо в `onDraw`, который идёт
**каждый кадр** — достаточно читать поле `TileEntity` во время отрисовки, и
анимация идёт без пересборки дерева. (См. `FurnaceFireWidget`,
`BrewProgressWidget` — реальные примеры в `com.AfterglowUI.client`.)

---

## 2. Скелет: `ModContainerScreen`

Не наследуйтесь от голого `GuiContainer`. Базовый класс
`com.AfterglowUI.client.mod.ModContainerScreen` уже даёт весь каркас экрана:

```
buildRoot()                       (final — фиксированный скелет)
  ├─ buildTitle()                 (плашка-баннер с glow + название)
  ├─ buildMachineInventory()      (nine-slice рамка вокруг…)
  │     └─ buildMachineContent()  (АБСТРАКТНЫЙ — ваша начинка)
  └─ buildPlayerInventory()       (3×9 инвентарь + 9 хотбар, в рамке)
```

Вам нужно реализовать **только** `getTitle()` и `buildMachineContent(Atlas)`.
Всё остальное переопределяется по желанию. Полезные хуки базы:

| хук | назначение |
|-----|-----------|
| `getTitle()` | название на баннере |
| `buildMachineContent(atlas)` | начинка машины (ваши слоты/бары/кнопки) |
| `getSectionLabel()` | таб «ОСНОВНОЕ» над названием (null = нет) |
| `getPlayerInventoryLabel()` | подпись над инвентарём («Инвентарь») |
| `titleGlowColor()` | цвет свечения под плашкой |
| `getSlotsGap()` / `getContentInset()` | зазор слотов / отступ до рамки |
| `slot(atlas, index)` | готовый слот, привязанный к индексу контейнера |
| `grid(atlas, start, rows, cols)` | прямоугольная сетка слотов |
| `buildToolbar(atlas)` | панель кнопок в правом-верхнем углу рамки |

Поля, которые база вычисляет из контейнера: `playerStart` (индекс первого слота
игрока), `machineSlots` (сколько слотов у машины), `inventorySlots` (сам
`Container`).

---

## 3. Полный пример экрана

`src/main/java/com/AfterglowUI/client/MetalFormerScreen.java`:

```java
package com.AfterglowUI.client;

import com.AfterglowUI.client.mod.ModContainerScreen;
import com.AfterglowUI.engine.core.Widget;
import com.AfterglowUI.engine.core.graphics.Color;
import com.AfterglowUI.engine.core.image.Atlas;
import com.AfterglowUI.engine.core.layout.Alignment;
import com.AfterglowUI.engine.core.layout.Arrangement;
import com.AfterglowUI.engine.core.layout.Box;
import com.AfterglowUI.engine.core.layout.Column;
import com.AfterglowUI.engine.core.layout.Row;
import com.AfterglowUI.engine.core.modifier.ModifiedWidget;
import com.AfterglowUI.engine.core.modifier.Modifier;
import com.AfterglowUI.engine.core.reactive.Computed;
import com.AfterglowUI.engine.core.widget.Bar;
import com.AfterglowUI.engine.core.widget.ImageButton;
import com.AfterglowUI.engine.dsl.UI;
import net.minecraft.inventory.Container;

import java.util.ArrayList;
import java.util.List;

/**
 * Демонстрационный экран «металлоформовочного механизма» на движке AfterglowUI.
 *
 * Раскладка машины: слева сетка выхода 4×3 (слоты 0..11), в центре прогресс-бар
 * и кнопка-режим с 3 состояниями, справа сетка входа 4×3 (слоты 12..23), снизу
 * ряд из 4 слотов-улучшений (24..27). По бокам всего блока — два синхронных бара
 * энергии. Слоты игрока (последние 36) рисует база.
 */
public final class MetalFormerScreen extends ModContainerScreen {

    private final String title;

    // Тема задаёт скин (рамка/слоты/glow). "industrialization" = циан-механизм.
    public MetalFormerScreen(Container container, String title) {
        super(container, "industrialization");
        this.title = title != null ? title : "Металлоформовщик";
    }

    @Override protected String getTitle() { return title; }
    @Override protected String getSectionLabel() { return "ОСНОВНОЕ"; }
    @Override protected String getPlayerInventoryLabel() { return "Инвентарь"; }

    // ── живые значения из вашего TileEntity ───────────────────────────────
    // Здесь — заглушки-сигналы. В реальном механизме верните прогресс/энергию
    // из TileEntity (как FurnaceArrowWidget читает getCookProgressScaled).
    private float progress01() { /* return tile.cookTime / (float) tile.cookTimeTotal; */ return 0.5f; }
    private float energy01()   { /* return tile.energy   / (float) tile.maxEnergy;     */ return 0.7f; }

    @Override
    protected Widget buildMachineContent(Atlas atlas) {
        // ── центр: прогресс-бар (горизонтальный, заполняется слева направо) ──
        // Bar читает прогресс из Readable<Float> — оборачиваем в Computed, чтобы
        // он перечитывался каждый кадр (значение живое).
        Bar progress = new Bar(AfterglowUIAtlases.bars(), "energy_fill",
                Computed.of(() -> progress01()))
                .direction(Bar.Direction.L2R)
                .size(60f, 5f)
                .tint(Color.rgb(0x57, 0xC8, 0xFF));

        // ── центр: кнопка-режим с 3 состояниями (default/hovered/clicked спрайты
        //    берутся из атласа по базовому пути). onClick шлёт ваш пакет режима. ──
        final int[] mode = {0};
        ImageButton modeBtn = new ImageButton(atlas,
                "widgets/button/container_sort/default",
                new ImageButton.OnClick() {
                    @Override public void onClick() {
                        mode[0] = (mode[0] + 1) % 3;   // 3 состояния
                        // sendModePacket(mode[0]);     // ваш network-пакет
                    }
                })
                .size(16f, 16f)
                .hoverAura(true);                       // пульсирующая аура на ховере

        Column center = new Column();
        center.arrangement(Arrangement.spacedBy(6));
        center.crossAlign(0.5f);
        center.setChildren(UI.list(progress, modeBtn));

        // ── бока: сетки выхода (0..11) и входа (12..23), 4 ряда × 3 столбца ──
        Widget output = grid(atlas, 0, 4, 3);
        Widget input  = grid(atlas, 12, 4, 3);

        // ── верхний ряд: [выход] [центр] [вход] ──
        Row topRow = new Row();
        topRow.arrangement(Arrangement.spacedBy(10));
        topRow.crossAlign(0.5f);                        // по вертикали — центр
        topRow.setChildren(UI.list(output, center, input));

        // ── низ: 4 слота улучшений (24..27) ──
        Widget upgrades = grid(atlas, 24, 1, 4);

        // ── всё вместе колонкой ──
        Column machine = new Column();
        machine.arrangement(Arrangement.spacedBy(8));
        machine.crossAlign(0.5f);
        machine.setChildren(UI.list(topRow, upgrades));

        // ── два бара энергии по бокам (вертикальные, снизу вверх, синхронные) ──
        // «Синхронные» = оба читают одно и то же значение energy01(), так что
        // показывают одинаковый уровень и анимируются вместе.
        Computed<Float> energy = Computed.of(() -> energy01());
        Bar energyLeft = new Bar(AfterglowUIAtlases.bars(), "energy_fill", energy)
                .direction(Bar.Direction.B2T).size(5f, 60f);
        Bar energyRight = new Bar(AfterglowUIAtlases.bars(), "energy_fill", energy)
                .direction(Bar.Direction.B2T).size(5f, 60f);

        Row withEnergy = new Row();
        withEnergy.arrangement(Arrangement.spacedBy(8));
        withEnergy.crossAlign(0.5f);
        withEnergy.setChildren(UI.list(energyLeft, machine, energyRight));

        return withEnergy;
    }
}
```

Регистрация подмены (если переодеваем ванильный/мод-GUI) — в
`GlobalGuiEvents.reskinVanilla()` по точному классу GUI:

```java
if (c == your.mod.GuiMetalFormer.class) {
    return new MetalFormerScreen(container, "Металлоформовщик");
}
```

…либо открывайте `MetalFormerScreen` напрямую из своего
`GuiHandler.getClientGuiElement()`.

---

## 4. Шпаргалка по виджетам

| виджет | для чего | ключевое |
|--------|----------|----------|
| `slot(atlas, i)` | ячейка контейнера #i | фон рисует движок, предмет — ваниль |
| `grid(atlas, start, rows, cols)` | прямоугольник слотов | индексы идут построчно от `start` |
| `Bar(atlas, region, progress)` | полоса заполнения | `.direction(L2R/R2L/B2T/T2B).size(w,h).tint()`; `progress` — `Readable<Float>` 0..1 |
| `ImageButton(atlas, base, onClick)` | кнопка-спрайт | состояния `base/{default,hovered,clicked,disabled}`; `.size().hoverAura().disabled()` |
| `Button(label, onClick)` | текстовая кнопка | `.colors(n,h,p).textColor().textScale()` |
| `UI.text(str)` | строка текста | `.style(new TextStyle(color, scale, shadow, centered, "nunito_bold"))` |
| `ImageView(atlas, region)` | картинка | `.tint().size().sharpness(null=чёткий пиксель-арт)` |
| `TankWidget` | бак жидкости | для флюид-машин |

Бар-атлас (`AfterglowUIAtlases.bars()`) содержит регионы заполнения:
`energy_fill`, `energy_rf_fill`, `mana_fill`, `essence_fill`, `condenser_fill`
(+ `*_particles_1/2` для анимации и `*_icon_full/empty` для иконок).

## 5. Раскладка: контейнеры и модификаторы

- **`Column`** — дети сверху вниз; **`Row`** — слева направо; **`Box`** — стопкой
  (z-порядок, для наложений типа «glow под плашкой»).
- `arrangement(Arrangement.spacedBy(n))` — фиксированный зазор `n` между детьми.
  Ещё есть `center()`, `spaceBetween()`, `spaceAround()`, `spaceEvenly()`.
- `crossAlign(0..1)` — выравнивание по поперечной оси (0=начало, 0.5=центр, 1=конец).
- **`Modifier`** оборачивает любой виджет через `new ModifiedWidget(w, mod)`:
  `Modifier.create().padding(l,t,r,b).offset(dx,dy).size(w,h).align(...).background(argb)`.
  Чтобы «увеличить рамку машины на N пикселей вправо/вниз» — добавьте правый/нижний
  `padding` на результат `buildMachineContent`.

## 6. Живые значения и реактивность

- `Signal<T>` — изменяемое значение: `Signal<Float> s = Signal.of(0f); s.set(0.8f);`
  Виджеты, читающие сигнал, сами перерисуются при изменении.
- `Computed.of(() -> ...)` — производное значение; пересчитывается, когда читаемые
  внутри сигналы меняются. Удобно для `progress01()` / `energy01()`.
- Если значение лежит в `TileEntity` и тикает на сервере — проще всего читать его
  прямо в `onDraw` своего виджета (как `FurnaceArrowWidget.getCookProgressScaled`),
  не заводя сигнал; кадр перерисовывается каждый тик отрисовки.

## 7. Темы (скины)

Конструктор второго аргумента — id темы. Это **единственное** место, где
выбирается внешний вид; путь к текстурам знает только тема. Доступные id (см.
`ScreenThemeRegistry`): `vanila` (серый), `industrialization` (циан),
`blood_magic`, `elder_magic`, `forestry`, `draconic_evolution`, `infinity`,
`pokestorm`, `decorative`, `miscellaneous`, `elven_magic`,
`shattered_dimensions`, `base` (= `loliutility`, розовый). Сменить скин всего
экрана = поменять одно слово в `super(container, "...")`.
