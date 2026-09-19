package dev.matswuuu.simulator.alien.incubator.controlpanel;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload.SlotData;
import dev.matswuuu.simulator.alien.incubator.controlpanel.ControlPanelMenuPayload.WorldData;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ControlPanelMenu {

    private static final int PAGE_SIZE = 36;

    private final SimulatorWorldService worldService;
    private final MessageService messageService;
    private final IncubatorService incubatorService;

    public ControlPanelMenu(SimulatorWorldService worldService,
                            MessageService messageService,
                            IncubatorService incubatorService) {
        this.worldService = worldService;
        this.messageService = messageService;
        this.incubatorService = incubatorService;

        messageService.registerListener(
                ControlPanelMenuPayload.REQUEST_CONTROL_PANEL_MENU, ControlPanelMenuPayload.class,
                this::loadSlots
        );
    }

    public void open(AlienSimulatorPlayer simulatorPlayer) {
        List<WorldData> worlds = worldService.getWorlds().stream()
                .sorted(Comparator.comparingInt(SimulatorWorld::getIndex))
                .map(simulatorWorld -> {
                    String worldId = simulatorWorld.getId();
                    List<Slot> worldSlots = Stream.concat(
                                    simulatorPlayer.getIncubatorSlots().values().stream(),
                                    simulatorPlayer.getFactorySlots().values().stream()
                            )
                            .filter(slot -> worldId.equals(slot.getWorldId()))
                            .toList();
                    int occupiedSlots = (int) worldSlots.stream()
                            .filter(ControlPanelMenu::isOccupied)
                            .count();
                    return new WorldData(
                            worldId,
                            simulatorWorld.getDisplayName(),
                            simulatorWorld.getDescription(),
                            simulatorWorld.getPreviewTexture().getPath(),
                            worldService.isAvailable(simulatorPlayer, simulatorWorld),
                            occupiedSlots,
                            worldSlots.size()
                    );
                })
                .collect(Collectors.toList());

        messageService.send(simulatorPlayer.getPlayer(), ControlPanelMenuPayload.OPEN_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(worlds));
    }

    public void loadSlots(Player player, ControlPanelMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String worldId = payload.getWorldId();

        List<Slot> slots = Stream.concat(
                        simulatorPlayer.getIncubatorSlots().values().stream(),
                        simulatorPlayer.getFactorySlots().values().stream()
                )
                .filter(slot -> worldId.equals(slot.getWorldId()))
                .sorted(Comparator.comparingInt(Slot::getIndex).thenComparing(Slot::getId))
                .toList();

        List<SlotData> batch = LazyLoadingUtils.getBatch(slots, PAGE_SIZE, payload.getOffset()).stream()
                .map(this::toSlotData)
                .collect(Collectors.toList());

        messageService.send(player, ControlPanelMenuPayload.RESPONSE_CONTROL_PANEL_MENU,
                new ControlPanelMenuPayload(worldId, slots.size(), batch));
    }

    private static boolean isOccupied(Slot slot) {
        if (slot instanceof IncubatorSlot incubatorSlot) {
            return incubatorSlot.getEgg() != null || incubatorSlot.getAlien() != null;
        } else if (slot instanceof FactorySlot factorySlot) {
            return factorySlot.getAlien() != null;
        }
        return false;
    }

    private SlotData toSlotData(Slot slot) {
        GameObject occupant = null;
        boolean factorySlot = false;
        if (slot instanceof IncubatorSlot incubatorSlot) {
            occupant = incubatorSlot.getEgg() != null ? incubatorSlot.getEgg() : incubatorSlot.getAlien();
        } else if (slot instanceof FactorySlot factorySlotSlot) {
            occupant = factorySlotSlot.getAlien();
            factorySlot = true;
        }
        boolean free = incubatorService.getSlotDefinition(slot.getId())
                .map(slotDefinition -> slotDefinition.isFree())
                .orElse(true);
        return new SlotData(
                slot.getSlotId(),
                slot.getIndex(),
                slot.getDisplayName(),
                slot.isAvailable(),
                factorySlot,
                free,
                occupant
        );
    }

}
