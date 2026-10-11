package dev.matswuuu.simulator.alien.galacticboss.hydra;

import lombok.Getter;

@Getter
public enum HydraPhase {

    SPAWN("Разрыв пространства"),
    AWAKENING("Пробуждение"),
    STELLAR_HUNT("Звёздная охота");

    private final String title;

    HydraPhase(String title) {
        this.title = title;
    }

}
