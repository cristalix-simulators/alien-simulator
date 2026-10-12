package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.AlienEgg;
import dev.matswuuu.simulator.alien.egg.EggHatchingService;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;

import java.util.*;

public class AutoGrowerMenu {

    private static final int PAGE_SIZE = 50;
    private final AutoGrowerService autoGrowerService;
    private final EggHatchingService eggHatchingService;
    private final AlienSimulatorPlayerService playerService;
    private final MessageService messageService;

    public AutoGrowerMenu(AutoGrowerService autoGrowerService,
                          EggHatchingService eggHatchingService,
                          AlienSimulatorPlayerService playerService,
                          MessageService messageService) {
        this.autoGrowerService = autoGrowerService;
        this.eggHatchingService = eggHatchingService;
        this.playerService = playerService;
        this.messageService = messageService;

        messageService.registerListener(
                AlienChannel.REQUEST_AUTO_GROWER_MENU, OpenAutoGrowerMenuPayload.class,
                this::loadItems
        );
        messageService.registerListener(
                AlienChannel.FILL_AUTO_GROWER_EGGS, AutoGrowerFillEggsPayload.class,
                this::fillEggs
        );
        messageService.registerListener(
                AlienChannel.CLAIM_ALL_GROWER_ALIENS, AutoGrowerClaimAllPayload.class,
                this::claimAliens
        );
        messageService.registerListener(
                AlienChannel.CLAIM_GROWER_ALIEN, AutoGrowerClaimAlienPayload.class,
                this::claimAlien
        );
        messageService.registerListener(
                AlienChannel.UPDATE_AUTO_GROWER, UpdateAutoGrowerPayload.class,
                this::updateAutoGrower
        );
    }

    public void open(AlienSimulatorPlayer simulatorPlayer, String worldId) {
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        boolean available = autoGrowerService.isAutoGrowerAvailable(simulatorPlayer);
        boolean autoMergeAvailable = autoGrowerService.isAutoMergeAvailable(simulatorPlayer);
        int maximumInputEggs = autoGrowerService.getInputEggsLimit();
        OpenAutoGrowerMenuPayload payload = new OpenAutoGrowerMenuPayload(worldId, maximumInputEggs, available, autoMergeAvailable);
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_AUTO_GROWER_MENU, payload);

        if (available) {
            updateAutoGrower(simulatorPlayer, autoGrower);
        }
    }

    public void loadItems(Player player, OpenAutoGrowerMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        Map<String, Integer> categoryOffsets = payload.getOffset();
        List<AlienEgg> inputEggs = autoGrower.getInputEggs();
        List<Alien> outputAliens = autoGrower.getOutputAliens();
        List<AlienEgg> playerEggs = eggHatchingService.filterPlaceableEggs(
                simulatorPlayer.getInventory().getItems(AlienEgg.class), worldId);

        Map<String, Integer> totalCount = Map.of(
                OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY, inputEggs.size(),
                OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY, outputAliens.size(),
                OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY, playerEggs.size()
        );

        Map<String, List<? extends GameObject>> items = new HashMap<>();
        for (var e : categoryOffsets.entrySet()) {
            String category = e.getKey();
            int offset = e.getValue();

            List<? extends GameObject> batch = switch (category) {
                case OpenAutoGrowerMenuPayload.INPUT_EGGS_CATEGORY ->
                        LazyLoadingUtils.getBatch(inputEggs, PAGE_SIZE, offset);
                case OpenAutoGrowerMenuPayload.OUTPUT_ALIENS_CATEGORY ->
                        LazyLoadingUtils.getBatch(outputAliens, PAGE_SIZE, offset);
                case OpenAutoGrowerMenuPayload.PLAYER_EGGS_CATEGORY ->
                        LazyLoadingUtils.getBatch(playerEggs, PAGE_SIZE, offset);
                default -> throw new IllegalStateException("Unknown category: " + category);
            };
            items.put(category, batch);
        }

        OpenAutoGrowerMenuPayload response = new OpenAutoGrowerMenuPayload(worldId, totalCount, items);
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.RESPONSE_AUTO_GROWER_MENU, response);
    }

    private void updateAutoGrower(AlienSimulatorPlayer simulatorPlayer, AutoGrower autoGrower) {
        String worldId = autoGrower.getWorldId();
        boolean enabled = autoGrower.isEnabled();
        boolean autoMerge = autoGrower.isAutoMerge();
        int incubatorSlots = simulatorPlayer.getAvailableIncubatorSlots(worldId).size();
        int growingEggs = autoGrower.getUsedSlots().size();
        int aliensDone = autoGrower.getOutputAliens().size();

        UpdateAutoGrowerPayload response = new UpdateAutoGrowerPayload(
                worldId,
                enabled,
                autoMerge,
                incubatorSlots,
                growingEggs,
                aliensDone
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.UPDATE_AUTO_GROWER, response);
    }

    public void fillEggs(Player player, AutoGrowerFillEggsPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!autoGrowerService.isAutoGrowerAvailable(simulatorPlayer)) return;
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        int availableSlots = autoGrowerService.getInputEggsLimit() - autoGrower.getInputEggs().size();
        if (availableSlots <= 0) {
            return;
        }

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        List<AlienEgg> eggs = eggHatchingService.filterPlaceableEggs(
                inventory.getItems(AlienEgg.class), worldId);
        List<AlienEgg> eggsToMove = LazyLoadingUtils.getBatch(eggs, availableSlots, 0);
        for (AlienEgg egg : eggsToMove) {
            playerService.takeItem(simulatorPlayer, egg);
            autoGrower.getInputEggs().add(egg);
        }

        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void claimAliens(Player player, AutoGrowerClaimAllPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!autoGrowerService.isAutoGrowerAvailable(simulatorPlayer)) return;
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        autoGrower.getOutputAliens().removeIf(alien -> playerService.addItem(simulatorPlayer, alien));
        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void claimAlien(Player player, AutoGrowerClaimAlienPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!autoGrowerService.isAutoGrowerAvailable(simulatorPlayer)) return;
        if (payload.getAlienId() == null) return;
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        autoGrower.getOutputAliens().stream()
                .filter(alien -> payload.getAlienId().equals(alien.getId()))
                .findFirst()
                .ifPresent(alien -> {
                    if (playerService.addItem(simulatorPlayer, alien)) {
                        autoGrower.getOutputAliens().remove(alien);
                    }
                });
        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void updateAutoGrower(Player player, UpdateAutoGrowerPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        if (!autoGrowerService.isAutoGrowerAvailable(simulatorPlayer)) return;
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        autoGrowerService.enableAutoGrower(autoGrower, payload.isEnabled());
        autoGrowerService.enableAutoMerge(autoGrower, payload.isAutoMerge());

        List<UUID> addInputEggs = payload.getAddInputsEggs() == null
                ? Collections.emptyList() : payload.getAddInputsEggs();
        for (UUID eggId : addInputEggs) {
            if (autoGrower.getInputEggs().size() >= autoGrowerService.getInputEggsLimit()) {
                break;
            }

            inventory.<AlienEgg>getItem(eggId).ifPresent(egg -> {
                if (!eggHatchingService.isPlacementAllowed(egg, worldId)) {
                    return;
                }

                playerService.takeItem(simulatorPlayer, egg);
                autoGrower.getInputEggs().add(egg);
            });
        }

        List<UUID> removeInputEggs = payload.getRemoveInputEggs() == null
                ? Collections.emptyList() : payload.getRemoveInputEggs();
        for (UUID eggId : removeInputEggs) {
            autoGrower.getInputEgg(eggId).ifPresent(egg -> {
                if (playerService.addItem(simulatorPlayer, egg)) {
                    autoGrower.getInputEggs().remove(egg);
                }
            });
        }
    }

}
