package dev.matswuuu.simulator.alien.incubator.listener;

import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.AlienChannel;
import dev.matswuuu.simulator.alien.alien.Alien;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.alien.incubator.ApplyEvolitePayload;
import dev.matswuuu.simulator.alien.incubator.FactorySlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorService;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlot;
import dev.matswuuu.simulator.alien.incubator.IncubatorSlotMenu;
import dev.matswuuu.simulator.alien.incubator.Slot;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.menu.MenuService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

public class ApplyEvolitePayloadListener implements PayloadListener<ApplyEvolitePayload> {

    private final IncubatorService incubatorService;
    private final IncubatorSlotMenu incubatorSlotMenu;
    private final AlienService alienService;
    private final MenuService menuService;

    public ApplyEvolitePayloadListener(IncubatorService incubatorService,
                                       IncubatorSlotMenu incubatorSlotMenu,
                                       AlienService alienService,
                                       MenuService menuService) {
        this.incubatorService = incubatorService;
        this.incubatorSlotMenu = incubatorSlotMenu;
        this.alienService = alienService;
        this.menuService = menuService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienChannel.APPLY_EVOLITE;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull ApplyEvolitePayload payload) {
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

        Optional<Evolite> evolite = simulatorPlayer.getInventory().getItem(payload.getEvoliteName());
        if (evolite.isEmpty()) {
            menuService.showError(simulatorPlayer, SimulatorI18n.of(AlienI18n.NO_EVOLITE_ITEM, payload.getEvoliteName()));
            return;
        }

        AlienEvolutionDefinition evolution;
        if (payload.getEvolutionName() == null) {
            evolution = alienService.pickRandomEvolution(evolite.get().getRarity());
        } else {
            evolution = alienService.getEvolutions(evolite.get().getRarity()).stream()
                    .filter(definition -> definition.getName().equals(payload.getEvolutionName()))
                    .findFirst()
                    .orElse(null);
            if (evolution == null) {
                menuService.showError(simulatorPlayer,
                        SimulatorI18n.of(AlienI18n.EVOLUTION_UNAVAILABLE, payload.getEvolutionName()));
                return;
            }
        }

        boolean applied = incubatorService.applyEvolution(simulatorPlayer, slot, alien, evolite.get(), evolution,
                payload.getEvolutionName() != null);
        if (applied) {
            incubatorSlotMenu.openAlienInfo(simulatorPlayer, slot, alien);
        }
    }

}
