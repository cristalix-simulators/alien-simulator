package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerClaimAllPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerFillEggsPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.tutorial.TutorialHintElement;
import dev.matswuuu.simulator.tutorial.TutorialService;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.Toggle;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.ToggleUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.tooltip.custom.data.TooltipData;
import lombok.Getter;
import lombok.Setter;

import java.util.*;
import java.util.stream.Collectors;

public class AutoGrowerMenu extends AbstractMenu {

    private static final V3 SLOT_SIZE = new V3(68, 68);
    private static final int EGG_COLUMNS = 4;
    private static final int EGG_ROWS = 4;
    private static final int ALIEN_COLUMNS = 4;
    private static final int ALIEN_ROWS = 4;
    private static final int INVENTORY_COLUMNS = 10;
    private static final int INVENTORY_ROWS = 3;
    private static final List<String> CATEGORIES = Arrays.asList(
            OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY,
            OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY,
            OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY
    );
    private static final String TUTORIAL_ID = "alien.auto_grower";

    private final Map<String, LazyVerticalScroll> scrolls = new HashMap<>();
    private final Text incubatorSlotsText;
    private final Text growingEggsText;
    private final Text aliensText;
    private Toggle enableToggle;

    @Setter
    @Getter
    private String worldId;
    @Setter
    private int maximumInputEggs;
    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();

    private int requestGeneration;
    private boolean updatingGrowerEnabled;

    public AutoGrowerMenu() {
        VerticalLayout inventoryLayout = inventoryLayout();
        VerticalLayout eggLayout = eggLayout();
        VerticalLayout alienLayout = alienLayout();

        TutorialHintElement inventoryHint = new TutorialHintElement(inventoryLayout)
                .setText("%color%Здесь Ваши яйца из инвентаря.\n%color%Нажмите на яйцо, чтобы отправить его в авто-выращиватель")
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        TutorialHintElement inputEggsHint = new TutorialHintElement(eggLayout)
                .setText("%color%Яйца в авто-выращивателе - здесь они растут.\n%color%Нажмите на яйцо, чтобы забрать его обратно")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement outputAliensHint = new TutorialHintElement(alienLayout)
                .setText("%color%Готовые пришельцы появляются здесь")
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);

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
                .addChild(inputEggsHint, arrowContainer, outputAliensHint);

        this.incubatorSlotsText = statisticsValueText();
        this.growingEggsText = statisticsValueText();
        this.aliensText = statisticsValueText();

        double statisticsX = (layout.getSizeX() - 8 - 8) / 3;
        CarvedRectangle slotStatistics = statisticsCarved(statisticsX, "Слотов в инкубаторе", incubatorSlotsText);
        CarvedRectangle eggStatistics = statisticsCarved(statisticsX, "Растет яиц", growingEggsText)
                .setTooltip(
                        TooltipData.builder()
                                .linesArray("Учитываются только те яйца, которые были посажены через авто-выращиватель")
                                .autoSkip(300)
                                .build()
                );
        CarvedRectangle alienStatistics = statisticsCarved(statisticsX, "Готово пришельцев", aliensText);
        HorizontalLayout statisticsBlock = new HorizontalLayout()
                .setSpacing(8)
                .addChild(slotStatistics, eggStatistics, alienStatistics);

        CarvedRectangle infoCarved = infoCarved()
                .setSize(new V3(layout.getSizeX(), 14 + 38 + 14));

        TutorialHintElement statisticsHint = new TutorialHintElement(statisticsBlock)
                .setText("%color%Статистика инкубатора: занятые слоты,\n%color%растущие яйца и готовые пришельцы")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement controlsHint = new TutorialHintElement(infoCarved)
                .setText("%color%Выключатель авто-выращивателя и быстрые действия:\n%color%заполнить слоты яйцами и забрать готовых пришельцев")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

        getRootElement()
                .addChild(statisticsHint, layout, controlsHint, inventoryHint);
        setHeader("Авто-выращиватель");

        getTutorialSequence().addHint(
                statisticsHint,
                inventoryHint,
                inputEggsHint,
                outputAliensHint,
                controlsHint
        );

        setGrowerEnabled(true);
        init();
    }

    private void configureScroll(String category, LazyVerticalScroll scroll) {
        scrolls.put(category, scroll);
        scroll.setHasMoreData(() -> hasMoreData(category));
        scroll.setTotalCount(() -> getTotalItemCount(category));
        scroll.setLoadedCount(() -> getLoadedItemCount(category));
        scroll.setLoadMore(offset -> load(category, offset));
    }

    private boolean hasMoreData(String category) {
        int total = totalCount.getOrDefault(category, -1);
        int loaded = getLoadedItemCount(category);
        return total == -1 || total > loaded;
    }

    private int getTotalItemCount(String category) {
        return totalCount.getOrDefault(category, 0);
    }

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
    }

    private VerticalLayout block(double x, String title, AbstractElement<?> element) {
        return new VerticalLayout()
                .setInset(14)
                .setSpacing(8)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(getTitleElement(title, x), element);
    }

    private Text statisticsValueText() {
        return new Text()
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
        LazyVerticalScroll eggScroll = new LazyVerticalScroll()
                .setElementSize(SLOT_SIZE)
                .setGrid(EGG_COLUMNS, EGG_ROWS)
                .setSpacing(8);
        configureScroll(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, eggScroll);
        return block(eggScroll.getSizeX(), "Яйца", eggScroll);
    }

    private VerticalLayout alienLayout() {
        LazyVerticalScroll alienScroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут готовые пришельцы")
                .setElementSize(SLOT_SIZE)
                .setGrid(ALIEN_COLUMNS, ALIEN_ROWS)
                .setSpacing(8);
        configureScroll(OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY, alienScroll);
        return block(alienScroll.getSizeX(), "Пришельцы", alienScroll);
    }

    private CarvedRectangle infoCarved() {
        Text enableText = new Text();
        this.enableToggle = new Toggle();
        enableToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            boolean enabled = enableToggle.getBooleanStatus();
            enableText.setValue(enabled ? "Включено" : "Выключено");
            if (!updatingGrowerEnabled) {
                sendUpdateAutoGrower(
                        Collections.emptyList(),
                        Collections.emptyList(),
                        enabled
                );
            }
        });

        HorizontalLayout toggleLayout = new HorizontalLayout()
                .setSpacing(8)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(enableText, enableToggle);

        Button fillEggButton = new Button("Заполнить яйцами");
        fillEggButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            MessageService.get().sendJson(
                    AlienChannel.FILL_AUTO_GROWER_EGGS,
                    new AutoGrowerFillEggsPayload(worldId)
            );
        });
        Button claimAllButton = new Button("Забрать готовых")
                .setButtonColor(ButtonColor.GREEN);
        claimAllButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            MessageService.get().sendJson(
                    AlienChannel.CLAIM_ALL_GROWER_ALIENS,
                    new AutoGrowerClaimAllPayload(worldId)
            );
        });

        HorizontalLayout buttonLayout = new HorizontalLayout()
                .setSpacing(10)
                .setPos(new V3(-14, 0))
                .setOriginAndAlign(Relative.RIGHT)
                .addChild(fillEggButton, claimAllButton);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(toggleLayout, buttonLayout);
    }

    private VerticalLayout inventoryLayout() {
        LazyVerticalScroll inventoryScroll = new LazyVerticalScroll()
                .setEmptyText("Здесь будут Ваши яйца")
                .setElementSize(SLOT_SIZE)
                .setGrid(INVENTORY_COLUMNS, INVENTORY_ROWS)
                .setSpacing(8);
        configureScroll(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, inventoryScroll);
        return block(inventoryScroll.getSizeX(), "Инвентарь", inventoryScroll);
    }

    private void load(String category, int offset) {
        LazyVerticalScroll scroll = scrolls.get(category);
        scroll.prepareLoading();

        int generation = requestGeneration;
        MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_AUTO_GROWER_MENU,
                new OpenAutoGrowerMenuPayload(worldId, category, offset),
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

//            updateStatistics(response);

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

    private void loadAll() {
        scrolls.values().forEach(LazyVerticalScroll::prepareLoading);

        int generation = requestGeneration;
        Map<String, Integer> offsets = new HashMap<>();
        CATEGORIES.forEach(category -> offsets.put(category, getLoadedItemCount(category)));

        OpenAutoGrowerMenuPayload payload = new OpenAutoGrowerMenuPayload();
        payload.setWorldId(worldId);
        payload.setOffset(offsets);

        MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_AUTO_GROWER_MENU,
                payload,
                AlienChannel.RESPONSE_AUTO_GROWER_MENU,
                OpenAutoGrowerMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }

            if (throwable != null) {
                CATEGORIES.forEach(this::renderItems);
                LoggerUtils.error("Unexpected error while loading auto-grower items", throwable);
                return;
            }

            Map<String, Integer> responseTotalCount = response.getTotalCount();
            if (responseTotalCount != null) {
                totalCount.putAll(responseTotalCount);
            }

            Map<String, List<? extends GameObject>> responseItems = response.getItems();
            if (responseItems != null) {
                responseItems.forEach((category, loadedItems) ->
                        items.computeIfAbsent(category, ignored -> new ArrayList<>()).addAll(loadedItems));
            }

            CATEGORIES.forEach(this::renderItems);
        });
    }

    private HasRarityElement createElement(String category, GameObject item) {
        HasRarityElement element = new HasRarityElement()
                .setItem((HasRarity) item);

        switch (category) {
            case OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY:
                element.registerEvent(ButtonLeftActionEvent.class, event -> removeInputEgg(element));
                break;
            case OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY:
                element.registerEvent(ButtonLeftActionEvent.class, event -> addInputEgg(element));
                break;
        }

        return element;
    }

    private void renderItems(String category) {
        LazyVerticalScroll scroll = scrolls.get(category);
        List<AbstractElement<?>> elements = items.getOrDefault(category, Collections.emptyList()).stream()
                .sorted(HasRarityElement.RARITY_DESC_COMPARATOR)
                .map(item -> createElement(category, item))
                .collect(Collectors.toList());

        if (OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY.equals(category)) {
            for (int index = elements.size(); index < maximumInputEggs; index++) {
                elements.add(new HasRarityElement());
            }
        }

        scroll.renderLoadedChildren(elements);
        updateState(category);
    }

    private void updateState(String category) {
        boolean hasMoreData = hasMoreData(category);
        boolean empty = getLoadedItemCount(category) == 0
                && totalCount.containsKey(category)
                && !hasMoreData;
        scrolls.get(category).updateLazyState(hasMoreData, empty);
    }

    public void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scrolls.values().forEach(LazyVerticalScroll::reset);
    }

    public void manualLoadingAll() {
        loadAll();
    }

    @Override
    public void open() {
        super.open();
        reset();
        manualLoadingAll();

        if (!TutorialService.get().hasRead(TUTORIAL_ID)) {
            getTutorialSequence().next(-1);
        }
    }

    @Override
    public String getTutorialId() {
        return TUTORIAL_ID;
    }

    @Override
    public boolean tryOpenTutorial() {
        return false;
    }

    public void setGrowerEnabled(boolean growerEnabled) {
        updatingGrowerEnabled = true;
        enableToggle.setStatusInstant(growerEnabled);
        updatingGrowerEnabled = false;
    }

    public void updateStatics(int incubatorSlots,
                              int growingEggs,
                              int aliensDone) {
        incubatorSlotsText.setValue(String.valueOf(incubatorSlots));
        growingEggsText.setValue(String.valueOf(growingEggs));
        aliensText.setValue(String.valueOf(aliensDone));
    }

    private void addInputEgg(HasRarityElement element) {
        int inputEggs = getTotalItemCount(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY);
        if (inputEggs >= maximumInputEggs) {
            raiseError(String.format("Максимум яиц (%s) уже находится в авто-выращивателе", maximumInputEggs));
            return;
        }

        totalCount.merge(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, 1, Integer::sum);
        totalCount.merge(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, -1, Integer::sum);

        GameObject item = (GameObject) element.getHasRarity();
        items.get(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY).add(item);
        items.get(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY).remove(item);

        renderItems(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY);
        renderItems(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY);

        sendUpdateAutoGrower(
                Collections.singletonList(((GameEgg) item).getId()),
                Collections.emptyList(),
                enableToggle.getBooleanStatus()
        );
    }

    private void removeInputEgg(HasRarityElement element) {
        totalCount.merge(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, -1, Integer::sum);
        totalCount.merge(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, 1, Integer::sum);

        GameObject item = (GameObject) element.getHasRarity();
        items.get(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY).remove(item);
        items.get(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY).add(item);

        renderItems(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY);
        renderItems(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY);

        sendUpdateAutoGrower(
                Collections.emptyList(),
                Collections.singletonList(((GameEgg) item).getId()),
                enableToggle.getBooleanStatus()
        );
    }

    private void sendUpdateAutoGrower(List<UUID> addInputEggs, List<UUID> removeInputEggs, boolean enabled) {
        MessageService.get().sendJson(
                AlienChannel.UPDATE_AUTO_GROWER,
                new UpdateAutoGrowerPayload(
                        worldId,
                        addInputEggs,
                        removeInputEggs,
                        enabled
                )
        );
    }

}
