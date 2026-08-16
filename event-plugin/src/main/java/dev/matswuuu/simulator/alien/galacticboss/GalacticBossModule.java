package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.simulator.alien.galacticboss.player.GalacticBossPlayerInitializer;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import tools.jackson.databind.ObjectMapper;

public class GalacticBossModule extends ArenaModule<GalacticBossConfigModule, GalacticBossArena> {

    public GalacticBossModule(GalacticBossArena arena,
                              ObjectMapper objectMapper,
                              GalacticBossConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new GalacticBossPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

}
