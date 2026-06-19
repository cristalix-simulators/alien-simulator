package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.GridLayout;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.scrollview.type.LazyVerticalScrollView;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.event.element.ToggleUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

public class AutoGrowerMenu extends AbstractMenu {

    private static final V3 SLOT_SIZE = new V3(68, 68);
    private static final int EGG_COLUMNS = 4;
    private static final int EGG_ROWS = 4;
    private static final int ALIEN_COLUMNS = 4;
    private static final int ALIEN_ROWS = 4;
    private static final int INVENTORY_COLUMNS = 10;
    private static final int INVENTORY_ROWS = 3;

    private LazyVerticalScrollView<GridLayout> eggScroll;
    private LazyVerticalScrollView<GridLayout> alienScroll;
    private LazyVerticalScrollView<GridLayout> inventoryScroll;

    private Toggle enableToggle;

    public AutoGrowerMenu() {
        VerticalLayout inventoryLayout = inventoryLayout();
        VerticalLayout eggLayout = eggLayout();
        VerticalLayout alienLayout = alienLayout();

        Text arrowText = new Text("\uE430")
                .setScale(4)
                .setOriginAndAlign(Relative.CENTER);
        double arrowX = inventoryLayout.getSizeX() - 14 - eggLayout.getSizeX() - 14 - alienLayout.getSizeX();
        Container arrowContainer = new Container()
                .setSize(new V3(arrowX, alienLayout.getSizeY()))
                .addChild(arrowText);

        HorizontalLayout layout = new HorizontalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(eggLayout, arrowContainer, alienLayout);

        double statisticsX = (layout.getSizeX() - 8 - 8) / 3;
        CarvedRectangle slotStatistics = statisticsCarved(statisticsX, "Слоты в инкубаторе");
        CarvedRectangle eggStatistics = statisticsCarved(statisticsX, "Растет яиц");
        CarvedRectangle alienStatistics = statisticsCarved(statisticsX, "Готово пришельцев");
        HorizontalLayout statisticsLayout = new HorizontalLayout()
                .setSpacing(8)
                .addChild(slotStatistics, eggStatistics, alienStatistics);

        CarvedRectangle infoCarved = infoCarved()
                .setSize(new V3(layout.getSizeX(), 14 + 38 + 14));
        getRootElement()
                .addChild(statisticsLayout, layout, infoCarved, inventoryLayout);
        setHeader("Авто-выращиватель");

        setGrowerEnabled(true);
    }

    private VerticalLayout block(double x,
                                 String title,
                                 AbstractElement<?> element) {
        Text titleText = new Text(title)
                .setId("title_text");
        Rectangle line = new Rectangle()
                .setColor(Palette.GRAY_62)
                .setSize(new V3(x, 2));
        return new VerticalLayout()
                .setInset(14)
                .setSpacing(8)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(titleText, line, element);
    }

    private CarvedRectangle statisticsCarved(double x, String title) {
        Text titleText = new Text(title)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(10, 10))
                .setOriginAndAlign(Relative.TOP_LEFT);
        Text valueText = new Text("???")
                .setId("value_text")
                .setPos(new V3(10, -10))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(x, 10 + 16 + 8 + 16 + 10))
                .addChild(titleText, valueText);
    }

    private VerticalLayout eggLayout() {
        eggScroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        SLOT_SIZE.getX() * EGG_COLUMNS + 8 * (EGG_COLUMNS - 1),
                        SLOT_SIZE.getY() * EGG_ROWS + 8 * (EGG_ROWS - 1)
                ));
        eggScroll.getHandle()
                .setColor(Palette.GREY_62);
        eggScroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        eggScroll.getLayout()
                .setColumns(INVENTORY_COLUMNS)
                .setSpacing(8);

        return block(eggScroll.getSizeX() + 14, "Яйца", new Wrapper(eggScroll));
    }

    private VerticalLayout alienLayout() {
        alienScroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        SLOT_SIZE.getX() * ALIEN_COLUMNS + 8 * (ALIEN_COLUMNS - 1),
                        SLOT_SIZE.getY() * ALIEN_ROWS + 8 * (ALIEN_ROWS - 1)
                ));
        alienScroll.getHandle()
                .setColor(Palette.GREY_62);
        alienScroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        alienScroll.getLayout()
                .setColumns(INVENTORY_COLUMNS)
                .setSpacing(8);

        return block(alienScroll.getSizeX() + 14, "Пришельцы", new Wrapper(alienScroll));
    }

    private CarvedRectangle infoCarved() {
        Text enableText = new Text();
        this.enableToggle = new Toggle();
        enableToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            boolean enabled = enableToggle.getBooleanStatus();
            enableText.setValue(enabled ? "Включено" : "Выключено");
        });

        HorizontalLayout toggleLayout = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(enableText, enableToggle);

        Button fillEggButton = new Button("Заполнить яйцами");
        Button takeAllButton = new Button("Забрать готовых")
                .setButtonColor(ButtonColor.GREEN);

        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(fillEggButton, takeAllButton);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(toggleLayout, buttonLayout);
    }

    private VerticalLayout inventoryLayout() {
        inventoryScroll = new LazyVerticalScrollView<>(GridLayout.class)
                .setSize(new V3(
                        SLOT_SIZE.getX() * INVENTORY_COLUMNS + 8 * (INVENTORY_COLUMNS - 1),
                        SLOT_SIZE.getY() * INVENTORY_ROWS + 8 * (INVENTORY_ROWS - 1)
                ));
        inventoryScroll.getHandle()
                .setColor(Palette.GREY_62);
        inventoryScroll.getBar()
                .setColor(Palette.GREY_DARK_62);
        inventoryScroll.getLayout()
                .setColumns(INVENTORY_COLUMNS)
                .setSpacing(8);

        for (int i = 0; i < 27; i++) {
            inventoryScroll.addChild(new HasRarityElement());
        }

        return block(inventoryScroll.getSizeX() + 14, "Инвентарь", new Wrapper(inventoryScroll));
    }

    public void setGrowerEnabled(boolean growerEnabled) {
        enableToggle.setStatusInstant(growerEnabled);
    }

}
