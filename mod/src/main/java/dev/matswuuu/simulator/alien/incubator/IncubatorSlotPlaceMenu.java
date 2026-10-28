package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.LoggerUtils;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.element.HasRarityElement;
import dev.matswuuu.simulator.element.Wrapper;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import dev.matswuuu.simulator.element.scroll.LazyVerticalScroll;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.game.IdentifiableGameObject;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.rare.HasRarity;
import dev.matswuuu.simulator.tutorial.TutorialSequence;
import dev.matswuuu.simulator.tutorial.hint.UIHintElement;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.layout.type.VerticalLayout;
import gg.cristalix.enginex.element.selector.DropDownList;
import gg.cristalix.enginex.element.selector.Switcher;
import gg.cristalix.enginex.event.element.ButtonLeftActionEvent;
import gg.cristalix.enginex.event.element.DropDownListSelectEvent;
import gg.cristalix.enginex.event.element.SwitcherUpdateEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

import java.util.*;
import java.util.stream.Collectors;

public class IncubatorSlotPlaceMenu extends AbstractMenu {

    private static final V3 ITEM_SIZE = new V3(68, 68);
    private static final int COLUMNS = 5;
    private static final int ROWS = 4;
    private static final String EGG_CATEGORY = "egg";

    private final LazyVerticalScroll scroll;
    private final Switcher categorySwitcher;
    private final UIHintElement eggHint = new UIHintElement("egg")
            .setText(SimulatorI18n.of(AlienI18n.SLOT_PLACE_EGG_HINT))
            .setTextOriginAndAlign(Relative.RIGHT, Relative.LEFT);

    private final Map<String, List<GameObject>> items = new HashMap<>();
    private final Map<String, Integer> totalCount = new HashMap<>();
    private List<String> categoryKeys = new ArrayList<>();
    private int slotId;
    private String worldId;
    private String selectedCategory;
    private Comparator<GameObject> activeItemComparator;
    private int requestGeneration;

    public IncubatorSlotPlaceMenu() {
        this.scroll = new LazyVerticalScroll()
                .setEmptyText(SimulatorI18n.of(AlienI18n.SLOT_PLACE_EMPTY))
                .setElementSize(ITEM_SIZE)
                .setGrid(COLUMNS, ROWS)
                .setSpacing(8);
        scroll.setHasMoreData(this::hasMoreData);
        scroll.setTotalCount(() -> totalCount.getOrDefault(selectedCategory, 0));
        scroll.setLoadedCount(items::size);
        scroll.setLoadMore(this::load);

        Map<String, Comparator<GameObject>> filters = new LinkedHashMap<>();
        filters.put(SimulatorI18n.of(AlienI18n.FILTER_RARITY_ASC), HasRarityElement.RARITY_ASC_COMPARATOR);
        filters.put(SimulatorI18n.of(AlienI18n.FILTER_RARITY_DESC), HasRarityElement.RARITY_DESC_COMPARATOR);
        DropDownList filterList = new DropDownList(filters.keySet())
                .setSize(new V3(scroll.getSizeX(), 38))
                .setIgnoreSelectedElement(true);
        filterList.registerEvent(DropDownListSelectEvent.class, event -> {
            String name = event.getDropDownElement().getName();
            activeItemComparator = filters.get(name);
            renderItems();
        });
        filterList.setSelected(0, true, true);

        this.categorySwitcher = new Switcher("")
                .setSize(new V3(scroll.getSizeX(), 38));
        categorySwitcher.registerEvent(SwitcherUpdateEvent.class, event -> {
            int index = Math.min(event.getIndex(), categoryKeys.size() - 1);
            selectCategory(categoryKeys.get(index));
        });

        VerticalLayout topLayout = new VerticalLayout()
                .setSpacing(10)
                .addChild(categorySwitcher, filterList);

        VerticalLayout layout = new VerticalLayout()
                .setInset(14)
                .setSpacing(14)
                .setColor(AbstractMenu.BACKGROUND_COLOR)
                .addChild(topLayout, scroll);

        UIHintElement itemsHint = new UIHintElement("items")
                .setText(SimulatorI18n.of(AlienI18n.SLOT_PLACE_ITEMS_HINT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(scroll);
        UIHintElement filterHint = new UIHintElement("filter")
                .setText(SimulatorI18n.of(AlienI18n.SLOT_PLACE_FILTER_HINT))
                .setTextOriginAndAlign(Relative.LEFT, Relative.RIGHT)
                .follow(filterList);

        Wrapper content = new Wrapper(layout);
        content.addChild(itemsHint, filterHint, eggHint);
        getRootElement()
                .addChild(content);

        TutorialSequence tutorialSequence = new TutorialSequence("alien.incubator-slot-place-menu");
        tutorialSequence.addHint(itemsHint, filterHint, eggHint);
        setInfoSequence(tutorialSequence);
        addTutorialSequence(tutorialSequence);
    }

    /**
     * Points the egg hint at the first egg of the loaded page, or clears it while the egg
     * category is not shown or has nothing to place.
     */
    private void bindEggHint(List<AbstractElement<?>> elements) {
        boolean showsEggs = EGG_CATEGORY.equals(selectedCategory) && !elements.isEmpty();
        eggHint.follow(showsEggs ? elements.get(0) : null);
    }

    private boolean hasMoreData() {
        int total = totalCount.getOrDefault(selectedCategory, -1);
        int loaded = getLoadedItemCount(selectedCategory);
        return total == -1 || total > loaded;
    }

    private int getLoadedItemCount(String category) {
        return items.getOrDefault(category, Collections.emptyList()).size();
    }

    private void selectCategory(String category) {
        if (Objects.equals(selectedCategory, category)) {
            return;
        }

        selectedCategory = category;
        requestGeneration++;
        scroll.finishLoading();

        renderItems();
    }

    private void load(int offset) {
        scroll.prepareLoading();

        String category = selectedCategory;
        int generation = requestGeneration;
        Map<String, Integer> o = new HashMap<>();
        o.put(category, offset);
        MessageService.get().sendAndAwait(
                AlienChannel.REQUEST_INCUBATOR_SLOT_ITEMS_MENU,
                new OpenSlotPlaceMenuPayload(worldId, o),
                AlienChannel.RESPONSE_INCUBATOR_SLOT_ITEMS_MENU,
                OpenSlotPlaceMenuPayload.class
        ).whenComplete((response, throwable) -> {
            if (generation != requestGeneration || !Objects.equals(category, selectedCategory)) {
                return;
            }

            if (throwable != null) {
                renderItems();
                LoggerUtils.error("Unexpected error while loading items", throwable);
                return;
            }

            int newTotalCount = response.getTotalCount().getOrDefault(category, 0);
            int oldTotalCount = totalCount.getOrDefault(category, 0);
            if (offset > 0 && newTotalCount != oldTotalCount) {
                reset();
                scroll.manualLoading();
                return;
            }

            this.totalCount.putAll(response.getTotalCount());
            response.getItems().forEach((key, value) ->
                    items.computeIfAbsent(key, k -> new ArrayList<>()).addAll(value));

            renderItems();
        });
    }

    private HasRarityElement createElement(GameObject item) {
        HasRarityElement element = new HasRarityElement()
                .setItem((HasRarity) item);
        element.registerEvent(ButtonLeftActionEvent.class, event -> {
            close();
            PlaceSlotOccupantPayload payload = new PlaceSlotOccupantPayload(
                    slotId,
                    ((IdentifiableGameObject) item).getId()
            );
            MessageService.get().sendJson(AlienChannel.PLACE_SLOT_OCCUPANT, payload);
        });
        return element;
    }

    private void renderItems() {
        if (activeItemComparator == null) return;
        List<AbstractElement<?>> elements = items.getOrDefault(selectedCategory, Collections.emptyList()).stream()
                .sorted(activeItemComparator)
                .map(this::createElement)
                .collect(Collectors.toList());
        scroll.renderLoadedChildren(elements);
        bindEggHint(elements);
        updateState();
    }

    private void updateState() {
        boolean hasMoreData = hasMoreData();

        boolean empty = getLoadedItemCount(selectedCategory) == 0
                && totalCount.containsKey(selectedCategory)
                && !hasMoreData;
        scroll.updateLazyState(hasMoreData, empty);
    }

    private void reset() {
        items.clear();
        totalCount.clear();
        requestGeneration++;
        scroll.reset();
    }

    public void open(Set<String> categories,
                     String slotDisplayName,
                     String worldId,
                     int slotId) {
        this.worldId = worldId;
        this.slotId = slotId;
        this.categoryKeys = new ArrayList<>(categories);
        categorySwitcher.setNames(categories.stream()
                .map(this::categoryLabel)
                .collect(Collectors.toList()));
        categorySwitcher.setSelectedInstant(0, true);
        double sizeX = scroll.getSizeX() / categorySwitcher.getSwitcherElements().size();
        categorySwitcher.getSwitcherElements().forEach(element -> element.setSizeX(sizeX));
        categorySwitcher.setEnabled(categories.size() > 1);

        open();
        reset();
        scroll.manualLoading();
        setHeader(slotDisplayName);
    }

    private String categoryLabel(String category) {
        if (EGG_CATEGORY.equals(category)) {
            return SimulatorI18n.of(AlienI18n.EGGS_LABEL);
        }
        if ("alien".equals(category)) {
            return SimulatorI18n.of(AlienI18n.ALIENS_LABEL);
        }
        return category;
    }

}
