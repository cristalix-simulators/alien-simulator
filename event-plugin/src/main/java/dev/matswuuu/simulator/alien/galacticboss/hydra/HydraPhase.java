package dev.matswuuu.simulator.alien.galacticboss.hydra;

import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import lombok.Getter;

@Getter
public enum HydraPhase {

    SPAWN(SimulatorI18n.of(AlienI18n.HYDRA_PHASE_SPAWN)),
    AWAKENING(SimulatorI18n.of(AlienI18n.HYDRA_PHASE_AWAKENING)),
    STELLAR_HUNT(SimulatorI18n.of(AlienI18n.HYDRA_PHASE_STELLAR_HUNT));

    private final String title;

    HydraPhase(String title) {
        this.title = title;
    }

}
