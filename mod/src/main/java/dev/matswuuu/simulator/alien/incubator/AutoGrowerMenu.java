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

import java.util.ArrayList;
import java.util.List;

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

    private static final Color PANEL_COLOR = Palette.BACKGROUND_COLOR;
    private static final Color DARK_PANEL_COLOR = Palette.GREY_DARK_86;
    private static final Color SLOT_COLOR = Palette.GREY_DARK_62;
    private static final Color SLOT_BORDER_COLOR = Palette.GREY_62;
    private static final Color LOCKED_SLOT_COLOR = Palette.BLACK_62;
    private static final Color MUTED_TEXT_COLOR = Palette.WHITE_62;
    private static final Color READY_ACCENT_COLOR = Palette.GREEN_LIGHT;
    private static final Color SELECTED_ACCENT_COLOR = Palette.BLUE_LIGHT;
    private static final Color MERGE_ACCENT_COLOR = Palette.YELLOW_LIGHT;

    private final Text slotsValueText;
    private final Text growingValueText;
    private final Text readyValueText;
    private final GridLayout eggSlotGrid;
    private final GridLayout alienSlotGrid;
    private final VerticalScrollView<GridLayout> inventoryScroll;
    private final Button collectReadyButton;
    private final Button fillEmptySlotsButton;

    public AutoGrowerMenu() {
        this.slotsValueText = summaryValueText(Palette.WHITE);
        this.growingValueText = summaryValueText(Palette.WHITE);
        this.readyValueText = summaryValueText(READY_ACCENT_COLOR);
        this.eggSlotGrid = slotGrid(EGG_COLUMNS, EGG_ROWS);
        this.alienSlotGrid = slotGrid(ALIEN_COLUMNS, ALIEN_ROWS);
        this.inventoryScroll = inventoryScroll();
        this.collectReadyButton = actionButton("Забрать готовых", ButtonColor.GREEN_62);
        this.fillEmptySlotsButton = actionButton("Заполнить пустые", ButtonColor.GREY_62);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(MENU_SPACING)
                .setColor(Palette.BACKGROUND_COLOR)
                .addChild(
                        summaryBlock(),
                        workbenchBlock(),
                        controlBlock(),
                        inventoryBlock()
                );

        getRootElement()
                .addChild(layout);
        setHeader("Авто-выращиватель");

        renderDemoState();
    }

    private HorizontalLayout summaryBlock() {
        return new HorizontalLayout()
                .setSpacing(8)
                .addChild(
                        summaryChip("Слоты", slotsValueText),
                        summaryChip("Растёт", growingValueText),
                        summaryChip("Готово", readyValueText)
                );
    }

    private CarvedRectangle summaryChip(String label, Text valueText) {
        Text labelText = new Text(label)
                .setColor(MUTED_TEXT_COLOR)
                .setPos(new V3(10, 9))
                .setOriginAndAlign(Relative.TOP_LEFT);
        valueText
                .setPos(new V3(10, -9))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);

        return new CarvedRectangle()
                .setSize(new V3(168, 58))
                .setColor(DARK_PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(labelText, valueText);
    }

    private Text summaryValueText(Color color) {
        return new Text()
                .setColor(color);
    }

    private HorizontalLayout workbenchBlock() {
        return new HorizontalLayout()
                .setSpacing(MENU_SPACING)
                .addChild(
                        slotPanel("Яйца", "перетащи из инвентаря", EGG_COLUMNS, eggSlotGrid),
                        growFlowBlock(),
                        slotPanel("Пришельцы", "готовы к сбору / мерджу", ALIEN_COLUMNS, alienSlotGrid)
                );
    }

    private VerticalLayout slotPanel(String title,
                                     String subtitle,
                                     int columns,
                                     GridLayout grid) {
        return new VerticalLayout()
                .setInset(PANEL_INSET)
                .setSpacing(10)
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(panelHead(title, subtitle, gridWidth(columns)), grid);
    }

    private Container panelHead(String title, String subtitle, double width) {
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

    private CarvedRectangle growFlowBlock() {
        Text arrowText = new Text("->")
                .setColor(READY_ACCENT_COLOR)
                .setOriginAndAlign(Relative.CENTER);

        return new CarvedRectangle()
                .setSize(new V3(80, panelHeight(ALIEN_ROWS)))
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(arrowText);
    }

    private CarvedRectangle controlBlock() {
        Text description = new Text("Переложи яйца из инвентаря в свободные слоты. Готовые яйца автоматически переходят в пришельцев.")
                .setAutoSkip(224)
                .setColor(MUTED_TEXT_COLOR)
                .setPos(new V3(10, 0))
                .setOriginAndAlign(Relative.LEFT);
        HorizontalLayout actions = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(-10, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(collectReadyButton, fillEmptySlotsButton);

        return new CarvedRectangle()
                .setSize(new V3(gridWidth(INVENTORY_COLUMNS) + PANEL_INSET * 2, 76))
                .setColor(PANEL_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR)
                .addChild(description, actions);
    }

    private Button actionButton(String text, ButtonColor color) {
        return new Button(text)
                .setButtonColor(color)
                .setSize(new V3(126, 38));
    }

    private VerticalLayout inventoryBlock() {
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

    private VerticalScrollView<GridLayout> inventoryScroll() {
        VerticalScrollView<GridLayout> scroll = new VerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        gridWidth(INVENTORY_COLUMNS),
                        gridHeight(INVENTORY_VISIBLE_ROWS)
                ));
        scroll.getHandle()
                .setColor(Palette.GREY_62);
        scroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        scroll.getLayout()
                .setColumns(INVENTORY_COLUMNS)
                .setRows(INVENTORY_ROWS)
                .setSpacing(SLOT_SPACING);
        return scroll;
    }

    private GridLayout slotGrid(int columns, int rows) {
        return new GridLayout(LayoutPriority.HORIZONTAL)
                .setColumns(columns)
                .setRows(rows)
                .setSpacing(SLOT_SPACING);
    }

    private void renderDemoState() {
        slotsValueText.setValue("3 / 20");
        growingValueText.setValue("2 яйца");
        readyValueText.setValue("1 пришелец");

        renderSlots(eggSlotGrid, eggSlots());
        renderSlots(alienSlotGrid, alienSlots());
        renderSlots(inventoryScroll, inventorySlots());
    }

    private void renderSlots(GridLayout grid, List<SlotView> slots) {
        grid.clearChildren();
        for (SlotView slot : slots) {
            grid.addChild(slotElement(slot));
        }
    }

    private void renderSlots(VerticalScrollView<GridLayout> scroll, List<SlotView> slots) {
        scroll.clearChildren();
        for (SlotView slot : slots) {
            scroll.addChild(slotElement(slot));
        }
    }

    private List<SlotView> eggSlots() {
        List<SlotView> slots = emptySlots(EGG_COLUMNS * EGG_ROWS);
        slots.set(0, SlotView.item(SlotState.SELECTED, IconType.EGG, Palette.GREEN_LIGHT, "64%"));
        slots.set(1, SlotView.item(SlotState.READY, IconType.EGG, Palette.BLUE_LIGHT, "готово"));
        slots.set(2, SlotView.item(SlotState.NORMAL, IconType.EGG, Palette.PURPLE_LIGHT, "18%"));
        slots.set(5, SlotView.locked());
        slots.set(8, SlotView.locked());
        slots.set(10, SlotView.locked());
        slots.set(11, SlotView.locked());
        return slots;
    }

    private List<SlotView> alienSlots() {
        List<SlotView> slots = emptySlots(ALIEN_COLUMNS * ALIEN_ROWS);
        slots.set(0, SlotView.item(SlotState.NORMAL, IconType.ALIEN, Palette.GREEN, "T1"));
        slots.set(1, SlotView.item(SlotState.MERGE, IconType.ALIEN, Palette.GREEN, "T1"));
        slots.set(2, SlotView.item(SlotState.READY, IconType.ALIEN, Palette.BLUE, "64"));
        slots.set(7, SlotView.locked());
        slots.set(11, SlotView.locked());
        slots.set(15, SlotView.locked());
        return slots;
    }

    private List<SlotView> inventorySlots() {
        List<SlotView> slots = emptySlots(INVENTORY_COLUMNS * INVENTORY_ROWS);
        slots.set(0, SlotView.item(SlotState.NORMAL, IconType.EGG, Palette.GREEN_LIGHT, "x3"));
        slots.set(1, SlotView.item(SlotState.NORMAL, IconType.EGG, Palette.BLUE_LIGHT, "x1"));
        slots.set(2, SlotView.item(SlotState.NORMAL, IconType.MINERAL, Palette.CYAN_LIGHT, "x8"));
        return slots;
    }

    private List<SlotView> emptySlots(int count) {
        List<SlotView> slots = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            slots.add(SlotView.empty());
        }
        return slots;
    }

    private CarvedRectangle slotElement(SlotView slot) {
        if (slot.locked) {
            return lockedSlotElement();
        }

        if (slot.empty) {
            return emptySlotElement();
        }

        return itemSlotElement(slot);
    }

    private CarvedRectangle itemSlotElement(SlotView slot) {
        CarvedRectangle slotElement = baseSlot()
                .setOutline(1)
                .setOutlineColor(slot.state.outlineColor);
        if (slot.state == SlotState.MERGE) {
            slotElement.setShadowSize(6)
                    .setShadowColor(MERGE_ACCENT_COLOR);
        }

        Text labelText = new Text(slot.label)
                .setColor(Palette.WHITE)
                .setPos(new V3(-3, -2))
                .setOriginAndAlign(Relative.BOTTOM_RIGHT);
        return slotElement.addChild(icon(slot.iconType, slot.iconColor), labelText);
    }

    private CarvedRectangle emptySlotElement() {
        CarvedRectangle mark = new CarvedRectangle()
                .setSize(new V3(24, 24))
                .setColor(Palette.WHITE.alpha(0.04))
                .setOutline(1)
                .setOutlineColor(Palette.WHITE.alpha(0.12))
                .setOriginAndAlign(Relative.CENTER);
        return baseSlot()
                .addChild(mark);
    }

    private CarvedRectangle lockedSlotElement() {
        Text lockText = new Text("?")
                .setColor(Palette.WHITE_28)
                .setOriginAndAlign(Relative.CENTER);
        return baseSlot()
                .setColor(LOCKED_SLOT_COLOR)
                .addChild(lockText);
    }

    private CarvedRectangle baseSlot() {
        return new CarvedRectangle()
                .setSize(new V3(SLOT_SIZE, SLOT_SIZE))
                .setColor(SLOT_COLOR)
                .setOutline(1)
                .setOutlineColor(SLOT_BORDER_COLOR);
    }

    private CarvedRectangle icon(IconType type, Color color) {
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

    private CarvedRectangle eye(V3 pos) {
        return new CarvedRectangle()
                .setSize(new V3(5, 5))
                .setColor(Palette.WHITE)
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

    private static class SlotView {

        private final boolean empty;
        private final boolean locked;
        private final SlotState state;
        private final IconType iconType;
        private final Color iconColor;
        private final String label;

        private SlotView(boolean empty,
                         boolean locked,
                         SlotState state,
                         IconType iconType,
                         Color iconColor,
                         String label) {
            this.empty = empty;
            this.locked = locked;
            this.state = state;
            this.iconType = iconType;
            this.iconColor = iconColor;
            this.label = label;
        }

        private static SlotView empty() {
            return new SlotView(true, false, null, null, null, null);
        }

        private static SlotView locked() {
            return new SlotView(false, true, null, null, null, null);
        }

        private static SlotView item(SlotState state, IconType iconType, Color iconColor, String label) {
            return new SlotView(false, false, state, iconType, iconColor, label);
        }

    }

    private enum SlotState {

        NORMAL(SLOT_BORDER_COLOR),
        SELECTED(SELECTED_ACCENT_COLOR),
        READY(READY_ACCENT_COLOR),
        MERGE(MERGE_ACCENT_COLOR);

        private final Color outlineColor;

        SlotState(Color outlineColor) {
            this.outlineColor = outlineColor;
        }

    }

    private enum IconType {

        EGG(new V3(28, 33), Palette.WHITE_86),
        ALIEN(new V3(29, 31), Palette.GREEN_LIGHT_86),
        MINERAL(new V3(28, 28), Palette.CYAN_LIGHT_86);

        private final V3 size;
        private final Color outlineColor;

        IconType(V3 size, Color outlineColor) {
            this.size = size;
            this.outlineColor = outlineColor;
        }

    }

}
