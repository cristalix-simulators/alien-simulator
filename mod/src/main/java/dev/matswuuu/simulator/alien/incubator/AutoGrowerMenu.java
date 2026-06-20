package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.element.LazyVerticalScroll;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.util.ScrollViewUtils;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.tooltip.Tooltip;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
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

import java.util.*;
import java.util.stream.Collectors;

public class AutoGrowerMenu extends AbstractMenu {

    private static final String INPUT_EGGS_CATEGORY = OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY;
    private static final String OUTPUT_ALIENS_CATEGORY = OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY;
    private static final String PLAYER_EGGS_CATEGORY = OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY;

    private static final V3 SLOT_SIZE = new V3(68, 68);
    private static final int EGG_COLUMNS = 4;
    private static final int EGG_ROWS = 4;
    private static final int ALIEN_COLUMNS = 4;
    private static final int ALIEN_ROWS = 4;
    private static final int INVENTORY_COLUMNS = 10;
    private static final int INVENTORY_ROWS = 3;

    private LazyVerticalScroll eggScroll;
    private LazyVerticalScroll alienScroll;
    private LazyVerticalScroll inventoryScroll;

    private Text incubatorSlotsText;
    private Text growingEggsText;
    private Text aliensText;
    private Toggle enableToggle;

    private final Map<String, LazyVerticalScroll> scrolls = new HashMap<>();
    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private int maximumInputEggs;
    private int requestGeneration;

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
        incubatorSlotsText = statisticsValueText();
        growingEggsText = statisticsValueText();
        aliensText = statisticsValueText();
        CarvedRectangle slotStatistics = statisticsCarved(statisticsX, "Слоты в инкубаторе", incubatorSlotsText);
        CarvedRectangle eggStatistics = statisticsCarved(statisticsX, "Растет яиц", growingEggsText);
        CarvedRectangle alienStatistics = statisticsCarved(statisticsX, "Готово пришельцев", aliensText);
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

    private void configureScroll(String category, LazyVerticalScroll scroll) {
        scrolls.put(category, scroll);
        scroll.setHasMoreData(() -> hasMoreData(category));
        scroll.setTotalCount(() -> totalCount.getOrDefault(category, -1));
        scroll.setLoadedCount(() -> getLoadedItemCount(category));
        scroll.setLoadMore(offset -> load(category, offset));
    }

    private boolean hasMoreData(String category) {
        int total = totalCount.getOrDefault(category, -1);
        int loaded = getLoadedItemCount(category);
        return total == -1 || total > loaded;
    }

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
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

    private Text statisticsValueText() {
        return new Text("???")
                .setId("value_text")
                .setPos(new V3(10, -10))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
    }

    private CarvedRectangle statisticsCarved(double x, String title, Text valueText) {
        Text titleText = new Text(title)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(10, 10))
                .setOriginAndAlign(Relative.TOP_LEFT);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(x, 10 + 16 + 8 + 16 + 10))
                .addChild(titleText, valueText);
    }

    private VerticalLayout eggLayout() {
        this.eggScroll = new LazyVerticalScroll()
                .setElementSize(SLOT_SIZE)
                .setGrid(EGG_COLUMNS, EGG_ROWS)
                .setSpacing(8);
        configureScroll(INPUT_EGGS_CATEGORY, eggScroll);

        return block(eggScroll.getSizeX() + 14, "Яйца", eggScroll);
    }

    private VerticalLayout alienLayout() {
        this.alienScroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут готовые пришельцы")
                .setElementSize(SLOT_SIZE)
                .setGrid(ALIEN_COLUMNS, ALIEN_ROWS)
                .setSpacing(8);
        configureScroll(OUTPUT_ALIENS_CATEGORY, alienScroll);

        return block(alienScroll.getSizeX() + 14, "Пришельцы", alienScroll);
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
        this.inventoryScroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут Ваши яйца")
                .setElementSize(SLOT_SIZE)
                .setGrid(INVENTORY_COLUMNS, INVENTORY_ROWS)
                .setSpacing(8);
        configureScroll(PLAYER_EGGS_CATEGORY, inventoryScroll);
        return block(inventoryScroll.getSizeX() + 14, "Инвентарь", inventoryScroll);
    }

    private void load(String category, int offset) {
        LazyVerticalScrollView<GridLayout> scroll = scrolls.get(category);
//        ScrollViewUtils.prepareLoading(scroll, emptyTextElements.get(category));

        int generation = requestGeneration;
        MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_AUTO_GROWER_MENU,
                new OpenAutoGrowerMenuPayload(category, offset),
                AlienChannel.RESPONSE_AUTO_GROWER_MENU,
                OpenAutoGrowerMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }

            if (throwable != null) {
                renderItems(category);
                LoggerUtils.error("Unexpected error while loading auto-grower items", throwable);
                return;
            }

            updateStatistics(response);

            Map<String, Integer> responseTotalCount = response.getTotalCount();
            int newTotalCount = responseTotalCount == null ? 0 : responseTotalCount.getOrDefault(category, 0);
            int oldTotalCount = totalCount.getOrDefault(category, 0);
            if (offset > 0 && newTotalCount != oldTotalCount) {
                reset();
                manualLoadingAll();
                return;
            }

            if (responseTotalCount != null) {
                totalCount.putAll(responseTotalCount);
            }

            List<? extends GameObject> loadedItems = Collections.emptyList();
            Map<String, List<? extends GameObject>> responseItems = response.getItems();
            if (responseItems != null && responseItems.containsKey(category)) {
                loadedItems = responseItems.get(category);
            }
            items.computeIfAbsent(category, ignored -> new ArrayList<>()).addAll(loadedItems);

            renderItems(category);
        });
    }

    private void updateStatistics(OpenAutoGrowerMenuPayload response) {
        incubatorSlotsText.setValue(String.valueOf(response.getIncubatorSlots()));
        growingEggsText.setValue(String.valueOf(response.getGrowingEggsCount()));
        aliensText.setValue(String.valueOf(response.getAliensCount()));
        maximumInputEggs = response.getMaximumInputEggs();
    }

    private HasRarityElement createElement(GameObject item) {
        HasRarityElement element = new HasRarityElement()
                .setItem((HasRarity) item);
        return element;
    }

    private void renderItems(String category) {
        LazyVerticalScrollView<GridLayout> scroll = scrolls.get(category);
        List<AbstractElement<?>> elements = items.getOrDefault(category, Collections.emptyList()).stream()
                .map(this::createElement)
                .collect(Collectors.toList());
        if (INPUT_EGGS_CATEGORY.equals(category)) {
            for (int index = elements.size(); index < maximumInputEggs; index++) {
                elements.add(new HasRarityElement());
            }
        }
        ScrollViewUtils.renderLoadedChildren(scroll, elements);
        updateState(category);
    }

    private void updateState(String category) {
        boolean hasMoreData = hasMoreData(category);
//        boolean empty = emptyTextElements.containsKey(category)
//                && getLoadedItemCount(category) == 0
//                && totalCount.containsKey(category)
//                && !hasMoreData;
//        ScrollViewUtils.updateLazyState(
//                scrolls.get(category),
//                emptyTextElements.get(category),
//                hasMoreData,
//                empty
//        );
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scrolls.values().forEach(LazyVerticalScroll::reset);
    }

    private void manualLoadingAll() {
        scrolls.values().forEach(LazyVerticalScroll::manualLoading);
    }

    @Override
    public void open() {
        super.open();
        reset();
        manualLoadingAll();
    }

    public void setGrowerEnabled(boolean growerEnabled) {
        enableToggle.setStatusInstant(growerEnabled);
    }

}
