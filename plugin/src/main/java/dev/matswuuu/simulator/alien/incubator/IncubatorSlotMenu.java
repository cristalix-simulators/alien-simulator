package dev.matswuuu.simulator.alien.incubator;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;

public class IncubatorSlotMenu {

    private final SimulatorWorldService worldService;
    private final MessageService messageService;

    public IncubatorSlotMenu(SimulatorWorldService worldService,
                             MessageService messageService) {
        this.worldService = worldService;
        this.messageService = messageService;
    }

    public void openPlace(AlienSimulatorPlayer simulatorPlayer,
                          IncubatorSlot incubatorSlot) {
        SimulatorWorld simulatorWorld = worldService.getWorld(incubatorSlot.getWorldId())
                .orElseThrow(() -> new RuntimeException("World not found"));

        var payload = new OpenSlotPlaceMenuPayload(
                simulatorWorld.getDisplayName(),
                incubatorSlot.getIndex(),
                incubatorSlot.getSlotId()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_INCUBATOR_SLOT_PLACE_MENU, payload);
    }

    public void openEggInfo(AlienSimulatorPlayer simulatorPlayer,
                            IncubatorSlot incubatorSlot) {
        SimulatorWorld simulatorWorld = worldService.getWorld(incubatorSlot.getWorldId())
                .orElseThrow(() -> new RuntimeException("World not found"));

        var payload = new OpenSlotInfoMenuPayload(
                simulatorWorld.getDisplayName(),
                incubatorSlot.getIndex(),
                incubatorSlot.getEgg()
        );
        messageService.send(simulatorPlayer.getPlayer(), AlienChannel.OPEN_INCUBATOR_SLOT_INFO_MENU, payload);
    }

}
