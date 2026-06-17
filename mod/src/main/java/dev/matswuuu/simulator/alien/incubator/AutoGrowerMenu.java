package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.LayoutPriority;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.VerticalScrollView;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class AutoGrowerMenu extends AbstractMenu {

    private static final int EGG_COLUMNS = 3;
    private static final int EGG_ROWS = 4;
    private static final int ALIEN_COLUMNS = 4;
    private static final int ALIEN_ROWS = 4;
    private static final int INVENTORY_COLUMNS = 9;
    private static final int INVENTORY_VISIBLE_ROWS = 2;
    private static final int INVENTORY_ROWS = 4;

    private static final double SLOT_SIZE = 48;
    private static final double SLOT_SPACING = 8;
    private static final double PANEL_INSET = 10;
    private static final double PANEL_HEAD_HEIGHT = 34;
    private static final double MENU_SPACING = 12;

    private static final Color PANEL_COLOR = new Color(42, 45, 45, 0.86);
    private static final Color DARK_PANEL_COLOR = new Color(26, 29, 28, 0.92);
    private static final Color SLOT_COLOR = new Color(37, 39, 39, 0.78);
    private static final Color SLOT_BORDER_COLOR = new Color(76, 80, 80, 1);
    private static final Color LOCKED_SLOT_COLOR = new Color(25, 27, 27, 0.85);
    private static final Color MUTED_TEXT_COLOR = new Color(184, 186, 173, 1);
    private static final Color GREEN_TEXT_COLOR = new Color(139, 221, 110, 1);
    private static final Color BLUE_ACCENT_COLOR = new Color(106, 165, 255, 1);
    private static final Color GOLD_ACCENT_COLOR = new Color(243, 177, 77, 1);

    public AutoGrowerMenu() {
        HorizontalLayout summaryLayout = new HorizontalLayout()
                .setSpacing(8)
                .addChild(
                        summaryChip("Слоты", "3 / 20", Palette.WHITE),
                        summaryChip("Растёт", "2 яйца", Palette.WHITE),
                        summaryChip("Готово", "1 пришелец", GREEN_TEXT_COLOR)
                );

        HorizontalLayout workbenchLayout = new HorizontalLayout()
                .setSpacing(MENU_SPACING)
                .addChild(
                        panel("Яйца", "перетащи из инвентаря", EGG_COLUMNS, EGG_ROWS, AutoGrowerMenu::eggSlot),
                        flowPanel(),
                        panel("Пришельцы", "готовы к сбору / мерджу", ALIEN_COLUMNS, ALIEN_ROWS, AutoGrowerMenu::alienSlot)
                );

        getRootElement()
                .addChild(new VerticalLayout()
                        .setInset(14)
                        .setSpacing(MENU_SPACING)
                        .setColor(AbstractMenu.BACKGROUND_COLOR)
                        .addChild(
                                summaryLayout,
                                workbenchLayout,
                                controlPanel(),
                                inventoryPanel()
                        ));
        setHeader("Авто-выращиватель");
    }

    private static CarvedRectangle summaryChip(String label, String value, Color valueColor) {
        CarvedRectangle chip = new CarvedRectangle()
                .setSize(new V3(168, 58))
                .setColor(DARK_PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR);
        Text labelText = new Text(label)
                .setColor(MUTED_TEXT_COLOR)
                .setPos(new V3(10, 9))
                .setOriginAndAlign(Relative.TOP_LEFT);
        Text valueText = new Text(value)
                .setColor(valueColor)
                .setPos(new V3(10, -9))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        return chip.addChild(labelText, valueText);
    }

    private static VerticalLayout panel(String title,
                                        String subtitle,
                                        int columns,
                                        int rows,
                                        SlotFactory slotFactory) {
        GridLayout grid = new GridLayout(LayoutPriority.HORIZONTAL)
                .setColumns(columns)
                .setRows(rows)
                .setSpacing(SLOT_SPACING);
        int slotCount = columns * rows;
        for (int i = 0; i < slotCount; i++) {
            grid.addChild(slotFactory.create(i));
        }

        return new VerticalLayout()
                .setInset(PANEL_INSET)
                .setSpacing(10)
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(panelHead(title, subtitle, gridWidth(columns)), grid);
    }

    private static Container panelHead(String title, String subtitle, double width) {
        Text titleText = new Text(title)
                .setOriginAndAlign(Relative.TOP_LEFT);
        Text subtitleText = new Text(subtitle)
                .setAutoSkip(width)
                .setColor(MUTED_TEXT_COLOR)
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
        return new Container()
                .setSize(new V3(width, PANEL_HEAD_HEIGHT))
                .addChild(titleText, subtitleText);
    }

    private static CarvedRectangle flowPanel() {
        CarvedRectangle flow = new CarvedRectangle()
                .setSize(new V3(80, panelHeight(ALIEN_ROWS)))
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR);
        Text arrowText = new Text("->")
                .setColor(GREEN_TEXT_COLOR)
                .setOriginAndAlign(Relative.CENTER);
        return flow.addChild(arrowText);
    }

    private static CarvedRectangle controlPanel() {
        CarvedRectangle panel = new CarvedRectangle()
                .setSize(new V3(gridWidth(INVENTORY_COLUMNS) + PANEL_INSET * 2, 76))
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR);
        Text description = new Text("Переложи яйца из инвентаря в свободные слоты. Готовые яйца автоматически переходят в пришельцев.")
                .setAutoSkip(224)
                .setColor(MUTED_TEXT_COLOR)
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        HorizontalLayout actions = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(-10, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(
                        actionButton("Забрать готовых", ButtonColor.GREEN_62),
                        actionButton("Заполнить пустые", ButtonColor.GREY_62)
                );
        return panel.addChild(description, actions);
    }

    private static Button actionButton(String text, ButtonColor color) {
        return new Button(text)
                .setButtonColor(color)
                .setSize(new V3(126, 38));
    }

    private static VerticalLayout inventoryPanel() {
        VerticalScrollView<GridLayout> inventoryScroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        gridWidth(INVENTORY_COLUMNS),
                        gridHeight(INVENTORY_VISIBLE_ROWS)
                ));
        inventoryScroll.getHandle()
                .setColor(Palette.GREY_62);
        inventoryScroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        inventoryScroll.getLayout()
                .setColumns(INVENTORY_COLUMNS)
                .setRows(INVENTORY_ROWS)
                .setSpacing(SLOT_SPACING);

        int slotCount = INVENTORY_COLUMNS * INVENTORY_ROWS;
        for (int i = 0; i < slotCount; i++) {
            inventoryScroll.addChild(inventorySlot(i));
        }

        return new VerticalLayout()
                .setInset(PANEL_INSET)
                .setSpacing(10)
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(
                        panelHead("Инвентарь", "яйца для загрузки в выращиватель", gridWidth(INVENTORY_COLUMNS)),
                        new Wrapper(inventoryScroll)
                );
    }

    private static CarvedRectangle eggSlot(int index) {
        if (index == 0) {
            return slot(SlotState.SELECTED, IconType.EGG, new Color(159, 214, 105, 1), "64%");
        }
        if (index == 1) {
            return slot(SlotState.READY, IconType.EGG, new Color(103, 184, 255, 1), "готово");
        }
        if (index == 2) {
            return slot(SlotState.NORMAL, IconType.EGG, new Color(183, 104, 255, 1), "18%");
        }
        if (index == 5 || index == 8 || index == 10 || index == 11) {
            return lockedSlot();
        }
        return emptySlot();
    }

    private static CarvedRectangle alienSlot(int index) {
        if (index == 0) {
            return slot(SlotState.NORMAL, IconType.ALIEN, new Color(53, 173, 127, 1), "T1");
        }
        if (index == 1) {
            return slot(SlotState.MERGE, IconType.ALIEN, new Color(53, 173, 127, 1), "T1");
        }
        if (index == 2) {
            return slot(SlotState.READY, IconType.ALIEN, new Color(79, 169, 255, 1), "64");
        }
        if (index == 7 || index == 11 || index == 15) {
            return lockedSlot();
        }
        return emptySlot();
    }

    private static CarvedRectangle inventorySlot(int index) {
        if (index == 0) {
            return slot(SlotState.NORMAL, IconType.EGG, new Color(159, 214, 105, 1), "x3");
        }
        if (index == 1) {
            return slot(SlotState.NORMAL, IconType.EGG, new Color(103, 184, 255, 1), "x1");
        }
        if (index == 2) {
            return slot(SlotState.NORMAL, IconType.MINERAL, new Color(123, 185, 211, 1), "x8");
        }
        return emptySlot();
    }

    private static CarvedRectangle slot(SlotState state, IconType iconType, Color iconColor, String label) {
        CarvedRectangle slot = baseSlot()
                .setOutline(1)
                .setOutlineColor(state.outlineColor);
        if (state == SlotState.MERGE) {
            slot.setShadowSize(6)
                    .setShadowColor(GOLD_ACCENT_COLOR);
        }

        Text labelText = new Text(label)
                .setColor(Palette.WHITE)
                .setPos(new V3(-3, -2))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT);
        return slot.addChild(icon(iconType, iconColor), labelText);
    }

    private static CarvedRectangle emptySlot() {
        CarvedRectangle slot = baseSlot();
        CarvedRectangle mark = new CarvedRectangle()
                .setSize(new V3(24, 24))
                .setColor(new Color(255, 255, 255, 0.04))
                .setOutline(1)
                .setOutlineColor(new Color(255, 255, 255, 0.12))
                .setOriginAndAlign(Relative.CENTER);
        return slot.addChild(mark);
    }

    private static CarvedRectangle lockedSlot() {
        CarvedRectangle slot = baseSlot()
                .setColor(LOCKED_SLOT_COLOR);
        Text lockText = new Text("?")
                .setColor(Palette.WHITE_28)
                .setOriginAndAlign(Relative.CENTER);
        return slot.addChild(lockText);
    }

    private static CarvedRectangle baseSlot() {
        return new CarvedRectangle()
                .setSize(new V3(SLOT_SIZE, SLOT_SIZE))
                .setColor(SLOT_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR);
    }

    private static CarvedRectangle icon(IconType type, Color color) {
        CarvedRectangle icon = new CarvedRectangle()
                .setSize(type.size)
                .setColor(color)
                .setOutline(2)
                .setOutlineColor(type.outlineColor)
                .setOriginAndAlign(Relative.TOP)
                .setPos(new V3(0, 7));
        if (type == IconType.MINERAL) {
            icon.setRotation(new V3(0, 0, 45));
        }
        if (type == IconType.ALIEN) {
            icon.addChild(
                    eye(new V3(-7, 10)),
                    eye(new V3(7, 10))
            );
        }
        return icon;
    }

    private static CarvedRectangle eye(V3 pos) {
        return new CarvedRectangle()
                .setSize(new V3(5, 5))
                .setColor(new Color(239, 255, 237, 1))
                .setPos(pos)
                .setOriginAndAlign(Relative.TOP);
    }

    private static double panelHeight(int rows) {
        return PANEL_INSET * 2 + PANEL_HEAD_HEIGHT + 10 + gridHeight(rows);
    }

    private static double gridWidth(int columns) {
        return SLOT_SIZE * columns + SLOT_SPACING * (columns - 1);
    }

    private static double gridHeight(int rows) {
        return SLOT_SIZE * rows + SLOT_SPACING * (rows - 1);
    }

    private interface SlotFactory {

        CarvedRectangle create(int index);

    }

    private enum SlotState {

        NORMAL(SLOT_BORDER_COLOR),
        SELECTED(BLUE_ACCENT_COLOR),
        READY(GREEN_TEXT_COLOR),
        MERGE(GOLD_ACCENT_COLOR);

        private final Color outlineColor;

        SlotState(Color outlineColor) {
            this.outlineColor = outlineColor;
        }

    }

    private enum IconType {

        EGG(new V3(28, 33), new Color(248, 255, 231, 1)),
        ALIEN(new V3(29, 31), new Color(197, 255, 201, 1)),
        MINERAL(new V3(28, 28), new Color(233, 252, 255, 1));

        private final V3 size;
        private final Color outlineColor;

        IconType(V3 size, Color outlineColor) {
            this.size = size;
            this.outlineColor = outlineColor;
        }

    }

}
