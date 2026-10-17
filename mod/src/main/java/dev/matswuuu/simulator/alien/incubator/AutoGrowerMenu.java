package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerClaimAlienPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerClaimAllPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.AutoGrowerFillEggsPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.OpenAutoGrowerMenuPayload;
import dev.matswuuu.simulator.alien.incubator.autogrower.UpdateAutoGrowerPayload;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.donate.DonateModal;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.tutorial.TutorialHintElement;
import gg.cristalix.enginex.animation.Animation;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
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
    private final DonateModal donateModal = new DonateModal();
    private final Text incubatorSlotsText;
    private final Text growingEggsText;
    private final Text aliensText;
    private Toggle enableToggle;
    private Toggle autoMergeToggle;
    private Button fillEggButton;
    private Button claimAllButton;

    @Setter
    private boolean available;
    @Setter
    private boolean autoMergeAvailable;
    @Setter
    @Getter
    private String worldId;
    @Setter
    private int maximumInputEggs;
    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();

    private int requestGeneration;

    public AutoGrowerMenu() {
        VerticalLayout inventoryLayout = inventoryLayout();
        VerticalLayout eggLayout = eggLayout();
        VerticalLayout alienLayout = alienLayout();

        TutorialHintElement inventoryHint = new TutorialHintElement(inventoryLayout)
                .setText("%color%Здесь показываются яйца из вашего инвентаря - нажав §r\uE3FE%color% ЛКМ на яйцо, вы поместите его в авто-выращиватель")
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT);
        TutorialHintElement inputEggsHint = new TutorialHintElement(eggLayout)
                .setText("%color%Здесь находятся загруженные яйца - нажав §r\uE3FE%color% ЛКМ на яйцо, вы вернёте его в инвентарь")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement outputAliensHint = new TutorialHintElement(alienLayout)
                .setText("%color%Здесь появляются выращенные пришельцы, готовые к выдаче")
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
                .setSize(new V3(layout.getSizeX(), 14 + 38 + 10 + 38 + 14));

        TutorialHintElement statisticsHint = new TutorialHintElement(statisticsBlock)
                .setText("%color%Здесь показано сколько яиц загружено, сколько из них растёт и сколько пришельцев готово")
                .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);
        TutorialHintElement controlsHint = new TutorialHintElement(infoCarved)
                .setText("%color%Нажав §r\uE3FE%color% ЛКМ на переключатель вы можете включить авто-выращиватель. Используйте кнопки, чтобы быстро заполнить свободные слоты яйцами или забрать готовых пришельцев")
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
        addModals(donateModal);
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
        Text enableText = new Text("Авто-выращивание");
        this.enableToggle = new Toggle();
        enableToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (!openModalIfNotAvailable()) {
                Animation.stop(enableToggle);
                enableToggle.setStatusInstant(!enableToggle.getBooleanStatus(), false);
                enableToggle.setStatusInstant(!enableToggle.getBooleanStatus(), false);
                enableToggle.setInteractive(true);
                return;
            }

            sendUpdateAutoGrower(
                    Collections.emptyList(),
                    Collections.emptyList(),
                    enableToggle.getBooleanStatus(),
                    autoMergeToggle.getBooleanStatus()
            );
        });
        HorizontalLayout enableLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(enableText, enableToggle);

        Text autoMergeText = new Text("Авто-скрещивание");
        this.autoMergeToggle = new Toggle();
        autoMergeToggle.registerEvent(ToggleUpdateEvent.class, event -> {
            if (!openAutoMergeModalIfNotAvailable()) {
                Animation.stop(autoMergeToggle);
                autoMergeToggle.setInteractive(true);
                autoMergeToggle.setStatusInstant(!autoMergeToggle.getBooleanStatus(), false);
                return;
            }

            sendUpdateAutoGrower(
                    Collections.emptyList(),
                    Collections.emptyList(),
                    enableToggle.getBooleanStatus(),
                    autoMergeToggle.getBooleanStatus()
            );
        });
        HorizontalLayout mergeLayout = new HorizontalLayout()
                .setSpacing(10)
                .addChild(autoMergeText, autoMergeToggle);

        VerticalLayout toggleLayout = new VerticalLayout()
                .setSpacing(14)
                .setPos(new V3(14, 0))
                .setOriginAndAlign(Relative.LEFT)
                .addChild(enableLayout, mergeLayout);

        this.fillEggButton = new Button("Нет яиц")
                .setButtonColorInstant(ButtonColor.RED)
                .setActiveInstant(false);
        fillEggButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (openModalIfNotAvailable()) {
                MessageService.get().sendJson(
                        AlienChannel.FILL_AUTO_GROWER_EGGS,
                        new AutoGrowerFillEggsPayload(worldId)
                );
            }
        });
        this.claimAllButton = new Button("Нет пришельцев")
                .setButtonColorInstant(ButtonColor.RED)
                .setActiveInstant(false);
        claimAllButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (openModalIfNotAvailable()) {
                MessageService.get().sendJson(
                        AlienChannel.CLAIM_ALL_GROWER_ALIENS,
                        new AutoGrowerClaimAllPayload(worldId)
                );
            }
        });

        VerticalLayout buttonLayout = new VerticalLayout()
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

    private boolean openModalIfNotAvailable() {
        if (available) return true;

        donateModal.load("auto-grower");
        donateModal.setOnSuccessPurchase(() -> available = true);
        donateModal.open();
        return false;
    }

    private boolean openAutoMergeModalIfNotAvailable() {
        if (autoMergeAvailable) return true;

        donateModal.load("auto-merge");
        donateModal.setOnSuccessPurchase(() -> autoMergeAvailable = true);
        donateModal.open();
        return false;
    }

    private void load(String category, int offset) {
        LazyVerticalScroll scroll = scrolls.get(category);
        scroll.prepareLoading();

        int generation = requestGeneration;
        String requestWorldId = worldId;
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

            if (response == null || !Objects.equals(requestWorldId, response.getWorldId())
                    || !Objects.equals(worldId, response.getWorldId())) {
                return;
            }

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
        String requestWorldId = worldId;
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

            if (response == null || !Objects.equals(requestWorldId, response.getWorldId())
                    || !Objects.equals(worldId, response.getWorldId())) {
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
            case OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY:
                element.registerEvent(ButtonLeftActionEvent.class, event -> claimOutputAlien(element));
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

        if (!scroll.isLoading()) {
            scroll.startLoading();
        }
        scroll.renderLoadedChildren(elements);
        updateState(category);
        updateActionButtons();
    }

    private void updateActionButtons() {
        boolean hasEggs = getTotalItemCount(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY) > 0;
        fillEggButton
                .setButtonColorInstant(hasEggs ? ButtonColor.BLUE : ButtonColor.RED)
                .setTextAndResize(hasEggs ? "Заполнить яйцами" : "Нет яиц")
                .setActiveInstant(hasEggs);

        boolean hasAliens = getTotalItemCount(OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY) > 0;
        claimAllButton
                .setButtonColorInstant(hasAliens ? ButtonColor.BLUE : ButtonColor.RED)
                .setTextAndResize(hasAliens ? "Забрать готовых" : "Нет пришельцев")
                .setActiveInstant(hasAliens);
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
    }

    @Override
    public String getTutorialId() {
        return TUTORIAL_ID;
    }

    public void setGrowerEnabled(boolean growerEnabled) {
        enableToggle.setStatusInstant(growerEnabled, false);
    }

    public void setAutoMerge(boolean autoMerge) {
        autoMergeToggle.setStatusInstant(autoMerge, false);
    }

    public void updateStatics(int incubatorSlots,
                              int growingEggs,
                              int aliensDone) {
        incubatorSlotsText.setValue(String.valueOf(incubatorSlots));
        growingEggsText.setValue(String.valueOf(growingEggs));
        aliensText.setValue(String.valueOf(aliensDone));
    }

    private void addInputEgg(HasRarityElement element) {
        if (!openModalIfNotAvailable()) return;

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
                Collections.singletonList(((AlienEgg) item).getId()),
                Collections.emptyList(),
                enableToggle.getBooleanStatus(),
                autoMergeToggle.getBooleanStatus()
        );
    }

    private void removeInputEgg(HasRarityElement element) {
        if (!openModalIfNotAvailable()) return;

        totalCount.merge(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, -1, Integer::sum);
        totalCount.merge(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, 1, Integer::sum);

        GameObject item = (GameObject) element.getHasRarity();
        items.get(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY).remove(item);
        items.get(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY).add(item);

        renderItems(OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY);
        renderItems(OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY);

        sendUpdateAutoGrower(
                Collections.emptyList(),
                Collections.singletonList(((AlienEgg) item).getId()),
                enableToggle.getBooleanStatus(),
                autoMergeToggle.getBooleanStatus()
        );
    }

    private void claimOutputAlien(HasRarityElement element) {
        if (!openModalIfNotAvailable()) return;

        GameObject item = (GameObject) element.getHasRarity();
        if (!(item instanceof Alien)) return;

        totalCount.merge(OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY, -1, Integer::sum);

        List<GameObject> outputAliens = items.get(OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY);
        if (outputAliens != null) {
            outputAliens.remove(item);
        }

        renderItems(OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY);

        MessageService.get().sendJson(
                AlienChannel.CLAIM_GROWER_ALIEN,
                new AutoGrowerClaimAlienPayload(worldId, ((Alien) item).getId())
        );
    }

    private void sendUpdateAutoGrower(List<UUID> addInputEggs,
                                      List<UUID> removeInputEggs,
                                      boolean enabled,
                                      boolean autoMerge) {
        MessageService.get().sendJson(
                AlienChannel.UPDATE_AUTO_GROWER,
                new UpdateAutoGrowerPayload(
                        worldId,
                        addInputEggs,
                        removeInputEggs,
                        enabled,
                        autoMerge
                )
        );
    }

}
