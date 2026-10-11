package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.incubator.OpenSlotPlaceMenuPayload;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Map;

public class RequestIncubatorSlotItemsMenuPayloadListener
        implements PayloadListener<OpenSlotPlaceMenuPayload> {

    private static final String EGG_CATEGORY = AlienEgg.TYPE;
    private static final String ALIEN_CATEGORY = Alien.TYPE;
    private static final int PAGE_SIZE = 50;

    private final EggHatchingService eggHatchingService;
    private final MessageService messageService;

    public RequestIncubatorSlotItemsMenuPayloadListener(EggHatchingService eggHatchingService,
                                                        MessageService messageService) {
        this.eggHatchingService = eggHatchingService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.REQUEST_INCUBATOR_SLOT_ITEMS_MENU;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull OpenSlotPlaceMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        Map.Entry<String, Integer> request = getRequestedCategory(payload);

        String category = request.getKey();
        String worldId = payload.getWorldId();
        int offset = Math.max(request.getValue() == null ? 0 : request.getValue(), 0);

        List<? extends GameObject> eggItems = getCategoryItems(simulatorPlayer, EGG_CATEGORY, worldId);
        List<? extends GameObject> alienItems = getCategoryItems(simulatorPlayer, ALIEN_CATEGORY, worldId);
        List<? extends GameObject> categoryItems = ALIEN_CATEGORY.equals(category) ? alienItems : eggItems;

        OpenSlotPlaceMenuPayload response = new OpenSlotPlaceMenuPayload();
        response.setWorldId(worldId);
        response.setTotalCount(Map.of(
                EGG_CATEGORY, eggItems.size(),
                ALIEN_CATEGORY, alienItems.size()
        ));
        response.setItems(Map.of(category, LazyLoadingUtils.getBatch(categoryItems, PAGE_SIZE, offset)));

        messageService.send(player, AlienChannel.RESPONSE_INCUBATOR_SLOT_ITEMS_MENU, response);
    }

    private Map.Entry<String, Integer> getRequestedCategory(OpenSlotPlaceMenuPayload payload) {
        Map<String, Integer> offset = payload.getOffset();
        if (offset == null || offset.isEmpty()) {
            return Map.entry(EGG_CATEGORY, 0);
        }
        return offset.entrySet().iterator().next();
    }

    private List<? extends GameObject> getCategoryItems(AlienSimulatorPlayer simulatorPlayer,
                                                         String category,
                                                         String worldId) {
        SimulatorPlayerInventory playerInventory = simulatorPlayer.getInventory();
        return switch (category) {
            case ALIEN_CATEGORY -> eggHatchingService.filterPlaceableAliens(
                    playerInventory.getItems(Alien.class), worldId);
            default -> eggHatchingService.filterPlaceableEggs(
                    playerInventory.getItems(AlienEgg.class), worldId);
        };
    }

}
