package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienEvolution;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.ClearEvolutionPayload;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public class ClearEvolutionPayloadListener implements PayloadListener<ClearEvolutionPayload> {

    private final IncubatorService incubatorService;
    private final IncubatorSlotMenu incubatorSlotMenu;
    private final MenuService menuService;

    public ClearEvolutionPayloadListener(IncubatorService incubatorService,
                                         IncubatorSlotMenu incubatorSlotMenu,
                                         MenuService menuService) {
        this.incubatorService = incubatorService;
        this.incubatorSlotMenu = incubatorSlotMenu;
        this.menuService = menuService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.CLEAR_EVOLUTION;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ClearEvolutionPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();

        Optional<FactorySlot> factorySlot = simulatorPlayer.getFactorySlot(payload.getSlotId());
        Slot slot;
        Alien alien;
        if (factorySlot.isPresent()) {
            slot = factorySlot.get();
            alien = factorySlot.get().getAlien();
        } else {
            Optional<IncubatorSlot> incubatorSlot = simulatorPlayer.getIncubatorSlot(payload.getSlotId());
            if (incubatorSlot.isEmpty()) {
                menuService.showError(simulatorPlayer, SimulatorI18n.of(AlienI18n.SLOT_NOT_FOUND));
                return;
            }
            slot = incubatorSlot.get();
            alien = incubatorSlot.get().getAlien();
        }
        if (alien == null) {
            menuService.showError(simulatorPlayer, SimulatorI18n.of(AlienI18n.NO_ALIEN_IN_SLOT));
            return;
        }

        AlienEvolution evolution = alien.getEvolutions().stream()
                .filter(definition -> definition.getName().equals(payload.getEvolutionName()))
                .findFirst()
                .orElse(null);
        if (evolution == null) {
            menuService.showError(simulatorPlayer,
                    SimulatorI18n.of(AlienI18n.ALIEN_HAS_NO_EVOLUTION, payload.getEvolutionName()));
            return;
        }

        boolean cleared = incubatorService.clearEvolution(simulatorPlayer, slot, alien, evolution);
        if (cleared) {
            incubatorSlotMenu.openAlienInfo(simulatorPlayer, slot, alien);
        }
    }

}
