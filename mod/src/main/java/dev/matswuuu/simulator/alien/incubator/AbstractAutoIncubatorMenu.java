package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rare.HasRarity;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.color.palette.MinecraftColor;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.element.layout.type.HorizontalLayout;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;
import lombok.Setter;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

/**
 * Common part of the menus that grow aliens from a stored egg queue: the input eggs, output aliens and
 * player inventory blocks with lazy loading, moving eggs in and out, claiming aliens and the fill / claim
 * all buttons. Subclasses build the layout around these blocks and talk to their own server endpoints.
 */
public abstract class AbstractAutoIncubatorMenu extends AbstractMenu {

    protected static final V3 SLOT_SIZE = new V3(68, 68);
    protected static final List<String> CATEGORIES = Arrays.asList(
            AutoIncubatorMenuCategory.OUTPUT_ALIENS,
            AutoIncubatorMenuCategory.PLAYER_EGGS,
            AutoIncubatorMenuCategory.INPUT_EGGS
    );
    private static final int EGG_COLUMNS = 4;
    private static final int EGG_ROWS = 4;
    private static final int ALIEN_COLUMNS = 4;
    private static final int ALIEN_ROWS = 4;
    private static final int INVENTORY_COLUMNS = 10;
    private static final int INVENTORY_ROWS = 3;

    private final Map<String, LazyVerticalScroll> scrolls = new HashMap<>();
    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private Button fillEggButton;
    private Button claimAllButton;

    @Setter
    @Getter
    private int maximumInputEggs;

    private int requestGeneration;

    /**
     * Requests items of the given categories starting at the given offsets.
     *
     * @return the loaded items, or a future completing with {@code null} when the response belongs to
     * another grower and must be ignored
     */
    protected abstract CompletableFuture<ItemsResponse> requestItems(Map<String, Integer> offsets);

    /**
     * Checks that the player may use the menu, telling them why not otherwise.
     */
    protected abstract boolean checkAvailable();

    protected abstract void sendAddInputEgg(UUID eggId);

    protected abstract void sendRemoveInputEgg(UUID eggId);

    protected abstract void sendClaimAlien(UUID alienId);

    protected abstract void sendFillEggs();

    protected abstract void sendClaimAllAliens();

    /**
     * Called after the items of a category are rendered.
     */
    protected void onItemsRendered(String category) {
    }

    protected VerticalLayout eggLayout() {
        LazyVerticalScroll eggScroll = new LazyVerticalScroll()
                .setElementSize(SLOT_SIZE)
                .setGrid(EGG_COLUMNS, EGG_ROWS)
                .setSpacing(8);
        configureScroll(AutoIncubatorMenuCategory.INPUT_EGGS, eggScroll);
        return block(eggScroll.getSizeX(), SimulatorI18n.of(AlienI18n.EGGS_LABEL), eggScroll);
    }

    protected VerticalLayout alienLayout() {
        LazyVerticalScroll alienScroll = new LazyVerticalScroll()
                .setEmptyText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_READY_EMPTY))
                .setElementSize(SLOT_SIZE)
                .setGrid(ALIEN_COLUMNS, ALIEN_ROWS)
                .setSpacing(8);
        configureScroll(AutoIncubatorMenuCategory.OUTPUT_ALIENS, alienScroll);
        return block(alienScroll.getSizeX(), SimulatorI18n.of(AlienI18n.AUTO_GROWER_ALIENS_BLOCK), alienScroll);
    }

    protected VerticalLayout inventoryLayout() {
        LazyVerticalScroll inventoryScroll = new LazyVerticalScroll()
                .setEmptyText(SimulatorI18n.of(AlienI18n.AUTO_GROWER_INVENTORY_EMPTY))
                .setElementSize(SLOT_SIZE)
                .setGrid(INVENTORY_COLUMNS, INVENTORY_ROWS)
                .setSpacing(8);
        configureScroll(AutoIncubatorMenuCategory.PLAYER_EGGS, inventoryScroll);
        return block(inventoryScroll.getSizeX(), SimulatorI18n.of(AlienI18n.AUTO_GROWER_INVENTORY_BLOCK), inventoryScroll);
    }

    /**
     * Lays out the input eggs and output aliens blocks with an arrow between them, stretched to the
     * inventory block width.
     */
    protected HorizontalLayout itemsLayout(AbstractElement<?> eggElement,
                                           AbstractElement<?> alienElement,
                                           double inventoryWidth) {
        Text arrowText = new Text("")
                .setScale(4)
                .setOriginAndAlign(Relative.CENTER);
        double arrowX = inventoryWidth - 14 - eggElement.getSizeX() - 14 - alienElement.getSizeX();
        Container arrowContainer = new Container()
                .setSize(new V3(arrowX, alienElement.getSizeY()))
                .addChild(arrowText);

        return new HorizontalLayout()
                .setSpacing(14)
                .setOriginAndAlign(Relative.CENTER)
                .addChild(eggElement, arrowContainer, alienElement);
    }

    protected Text statisticsValueText() {
        return new Text()
                .setPos(new V3(10, -10))
                .setOriginAndAlign(Relative.BOTTOM_LEFT);
    }

    protected CarvedRectangle statisticsCarved(double x, String title, Text valueText) {
        Text titleText = new Text(title)
                .setColor(MinecraftColor.MINECRAFT_7)
                .setPos(new V3(10, 10))
                .setOriginAndAlign(Relative.TOP_LEFT);

        return new CarvedRectangle()
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .setSize(new V3(x, 10 + 16 + 8 + 16 + 10))
                .addChild(titleText, valueText);
    }

    protected Button fillEggButton() {
        this.fillEggButton = new Button(SimulatorI18n.of(AlienI18n.AUTO_GROWER_NO_EGGS))
                .setButtonColorInstant(ButtonColor.RED)
                .setActiveInstant(false);
        fillEggButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (checkAvailable()) {
                sendFillEggs();
            }
        });
        return fillEggButton;
    }

    protected Button claimAllButton() {
        this.claimAllButton = new Button(SimulatorI18n.of(AlienI18n.AUTO_GROWER_NO_ALIENS))
                .setButtonColorInstant(ButtonColor.RED)
                .setActiveInstant(false);
        claimAllButton.registerEvent(ButtonLeftActionEvent.class, event -> {
            if (checkAvailable()) {
                sendClaimAllAliens();
            }
        });
        return claimAllButton;
    }

    protected int getTotalItemCount(String category) {
        return totalCount.getOrDefault(category, 0);
    }

    private VerticalLayout block(double x, String title, AbstractElement<?> element) {
        return new VerticalLayout()
                .setInset(14)
                .setSpacing(8)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(getTitleElement(title, x), element);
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

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
    }

    private void load(String category, int offset) {
        LazyVerticalScroll scroll = scrolls.get(category);
        scroll.prepareLoading();

        int generation = requestGeneration;
        Map<String, Integer> offsets = new HashMap<>();
        offsets.put(category, offset);
        requestItems(offsets).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }

            if (throwable != null) {
                renderItems(category);
                LoggerUtils.error("Unexpected error while loading auto incubator items", throwable);
                return;
            }

            if (response == null) {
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
        Map<String, Integer> offsets = new HashMap<>();
        CATEGORIES.forEach(category -> offsets.put(category, getLoadedItemCount(category)));

        requestItems(offsets).whenComplete((response, throwable) -> {
            if (generation != requestGeneration) {
                return;
            }

            if (throwable != null) {
                CATEGORIES.forEach(this::renderItems);
                LoggerUtils.error("Unexpected error while loading auto incubator items", throwable);
                return;
            }

            if (response == null) {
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
            case AutoIncubatorMenuCategory.INPUT_EGGS:
                element.registerEvent(ButtonLeftActionEvent.class, event -> removeInputEgg(element));
                break;
            case AutoIncubatorMenuCategory.PLAYER_EGGS:
                element.registerEvent(ButtonLeftActionEvent.class, event -> addInputEgg(element));
                break;
            case AutoIncubatorMenuCategory.OUTPUT_ALIENS:
                element.registerEvent(ButtonLeftActionEvent.class, event -> claimOutputAlien(element));
                break;
        }

        return element;
    }

    protected void renderItems(String category) {
        LazyVerticalScroll scroll = scrolls.get(category);
        List<AbstractElement<?>> elements = items.getOrDefault(category, Collections.emptyList()).stream()
                .sorted(HasRarityElement.RARITY_DESC_COMPARATOR)
                .map(item -> createElement(category, item))
                .collect(Collectors.toList());

        if (AutoIncubatorMenuCategory.INPUT_EGGS.equals(category)) {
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
        onItemsRendered(category);
    }

    private void updateActionButtons() {
        if (fillEggButton != null) {
            boolean hasEggs = getTotalItemCount(AutoIncubatorMenuCategory.PLAYER_EGGS) > 0;
            fillEggButton
                    .setButtonColorInstant(hasEggs ? ButtonColor.BLUE : ButtonColor.RED)
                    .setTextAndResize(hasEggs ? SimulatorI18n.of(AlienI18n.AUTO_GROWER_FILL_EGGS) : SimulatorI18n.of(AlienI18n.AUTO_GROWER_NO_EGGS))
                    .setActiveInstant(hasEggs);
        }

        if (claimAllButton != null) {
            boolean hasAliens = getTotalItemCount(AutoIncubatorMenuCategory.OUTPUT_ALIENS) > 0;
            claimAllButton
                    .setButtonColorInstant(hasAliens ? ButtonColor.BLUE : ButtonColor.RED)
                    .setTextAndResize(hasAliens ? SimulatorI18n.of(AlienI18n.AUTO_GROWER_CLAIM_READY) : SimulatorI18n.of(AlienI18n.AUTO_GROWER_NO_ALIENS))
                    .setActiveInstant(hasAliens);
        }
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

    private void addInputEgg(HasRarityElement element) {
        if (!checkAvailable()) return;

        int inputEggs = getTotalItemCount(AutoIncubatorMenuCategory.INPUT_EGGS);
        if (inputEggs >= maximumInputEggs) {
            raiseError(SimulatorI18n.of(AlienI18n.AUTO_GROWER_MAX_EGGS, maximumInputEggs));
            return;
        }

        moveItem(element, AutoIncubatorMenuCategory.PLAYER_EGGS, AutoIncubatorMenuCategory.INPUT_EGGS);
        sendAddInputEgg(((AlienEgg) element.getHasRarity()).getId());
    }

    private void removeInputEgg(HasRarityElement element) {
        if (!checkAvailable()) return;

        moveItem(element, AutoIncubatorMenuCategory.INPUT_EGGS, AutoIncubatorMenuCategory.PLAYER_EGGS);
        sendRemoveInputEgg(((AlienEgg) element.getHasRarity()).getId());
    }

    private void moveItem(HasRarityElement element, String fromCategory, String toCategory) {
        totalCount.merge(fromCategory, -1, Integer::sum);
        totalCount.merge(toCategory, 1, Integer::sum);

        GameObject item = (GameObject) element.getHasRarity();
        items.computeIfAbsent(fromCategory, ignored -> new ArrayList<>()).remove(item);
        items.computeIfAbsent(toCategory, ignored -> new ArrayList<>()).add(item);

        renderItems(AutoIncubatorMenuCategory.INPUT_EGGS);
        renderItems(AutoIncubatorMenuCategory.PLAYER_EGGS);
    }

    private void claimOutputAlien(HasRarityElement element) {
        if (!checkAvailable()) return;

        GameObject item = (GameObject) element.getHasRarity();
        if (!(item instanceof Alien)) return;

        totalCount.merge(AutoIncubatorMenuCategory.OUTPUT_ALIENS, -1, Integer::sum);

        List<GameObject> outputAliens = items.get(AutoIncubatorMenuCategory.OUTPUT_ALIENS);
        if (outputAliens != null) {
            outputAliens.remove(item);
        }

        renderItems(AutoIncubatorMenuCategory.OUTPUT_ALIENS);
        sendClaimAlien(((Alien) item).getId());
    }

    @Getter
    protected static final class ItemsResponse {

        private final Map<String, Integer> totalCount;
        private final Map<String, List<? extends GameObject>> items;

        public ItemsResponse(Map<String, Integer> totalCount,
                             Map<String, List<? extends GameObject>> items) {
            this.totalCount = totalCount;
            this.items = items;
        }

    }

}
