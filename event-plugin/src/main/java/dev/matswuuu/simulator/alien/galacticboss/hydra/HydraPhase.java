package dev.matswuuu.simulator.alien.galacticboss.hydra;

import dev.matswuuu.simulator.alien.i18n.SimulatorI18n;
import lombok.Getter;

@Getter
public enum HydraPhase {

    SPAWN(SimulatorI18n.of(SimulatorI18n.HYDRA_PHASE_SPAWN)),
    AWAKENING(SimulatorI18n.of(SimulatorI18n.HYDRA_PHASE_AWAKENING)),
    STELLAR_HUNT(SimulatorI18n.of(SimulatorI18n.HYDRA_PHASE_STELLAR_HUNT));

    private final String title;

    HydraPhase(String title) {
        this.title = title;
    }

}
