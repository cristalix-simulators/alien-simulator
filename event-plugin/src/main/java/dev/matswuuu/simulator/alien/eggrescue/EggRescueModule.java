package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.simulator.alien.eggrescue.player.EggRescuePlayerInitializer;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import tools.jackson.databind.ObjectMapper;

public class EggRescueModule extends ArenaModule<EggRescueConfigModule, EggRescueArena> {

    public EggRescueModule(EggRescueArena arena,
                           ObjectMapper objectMapper,
                           EggRescueConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new EggRescuePlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

}
