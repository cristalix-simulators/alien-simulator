package dev.matswuuu.simulator.alien.incubator.autogrower;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.egg.GameEgg;
import dev.matswuuu.simulator.alien.player.AlienPlayerInventory;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerService;
import dev.matswuuu.simulator.alien.util.LazyLoadingUtils;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class AutoGrowerMenu {

    private static final int PAGE_SIZE = 50;
    private final AutoGrowerService autoGrowerService;
    private final AlienSimulatorPlayerService playerService;
    private final MessageService messageService;

    public AutoGrowerMenu(AutoGrowerService autoGrowerService,
                          AlienSimulatorPlayerService playerService,
                          MessageService messageService) {
        this.autoGrowerService = autoGrowerService;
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
                AlienChannel.UPDATE_AUTO_GROWER, UpdateAutoGrowerPayload.class,
                this::updateAutoGrower
        );
    }

    public void open(AlienSimulatorPlayer simulatorPlayer, String worldId) {
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        int maximumInputEggs = autoGrowerService.getInputEggsLimit();
        OpenAutoGrowerMenuPayload payload = new OpenAutoGrowerMenuPayload(worldId, maximumInputEggs);
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_AUTO_GROWER_MENU, payload);

        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void loadItems(Player player, OpenAutoGrowerMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        Map<String, Integer> categoryOffsets = payload.getOffset();
        List<GameEgg> inputEggs = autoGrower.getInputEggs();
        List<Alien> outputAliens = autoGrower.getOutputAliens();
        List<GameEgg> playerEggs = simulatorPlayer.getInventory().getItems(GameEgg.class);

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
        int incubatorSlots = simulatorPlayer.getIncubatorSlots(worldId).size();
        int growingEggs = autoGrower.getUsedSlots().size();
        int aliensDone = autoGrower.getOutputAliens().size();

        UpdateAutoGrowerPayload response = new UpdateAutoGrowerPayload(
                worldId,
                enabled,
                incubatorSlots,
                growingEggs,
                aliensDone
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.UPDATE_AUTO_GROWER, response);
    }

    public void fillEggs(Player player, AutoGrowerFillEggsPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        int availableSlots = autoGrowerService.getInputEggsLimit() - autoGrower.getInputEggs().size();
        if (availableSlots <= 0) {
            return;
        }

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        List<GameEgg> eggs = new ArrayList<>(inventory.getItems(GameEgg.class));
        List<GameEgg> eggsToMove = LazyLoadingUtils.getBatch(eggs, availableSlots, 0);
        for (GameEgg egg : eggsToMove) {
            playerService.removeItem(simulatorPlayer, egg);
            autoGrower.getInputEggs().add(egg);
        }

        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void claimAliens(Player player, AutoGrowerClaimAllPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        autoGrower.getOutputAliens().removeIf(alien -> playerService.addItem(simulatorPlayer, alien));
        updateAutoGrower(simulatorPlayer, autoGrower);
    }

    public void updateAutoGrower(Player player, UpdateAutoGrowerPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();
        AutoGrower autoGrower = simulatorPlayer.getAutoGrower(worldId)
                .orElseThrow(() -> new IllegalStateException("No auto grower found for %s".formatted(worldId)));

        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();
        autoGrowerService.enableAutoGrower(simulatorPlayer, autoGrower, payload.isEnabled());

        List<UUID> addInputEggs = payload.getAddInputsEggs() == null
                ? Collections.emptyList() : payload.getAddInputsEggs();
        for (UUID eggId : addInputEggs) {
            if (autoGrower.getInputEggs().size() >= autoGrowerService.getInputEggsLimit()) {
                break;
            }

            inventory.<GameEgg>getItem(eggId).ifPresent(egg -> {
                playerService.removeItem(simulatorPlayer, egg);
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
