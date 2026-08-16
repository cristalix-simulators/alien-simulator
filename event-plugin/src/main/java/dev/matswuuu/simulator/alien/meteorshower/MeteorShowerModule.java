package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.simulator.alien.meteorshower.player.MeteorShowerPlayerInitializer;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import tools.jackson.databind.ObjectMapper;

public class MeteorShowerModule extends ArenaModule<MeteorShowerConfigModule, MeteorShowerArena> {

    public MeteorShowerModule(MeteorShowerArena arena,
                              ObjectMapper objectMapper,
                              MeteorShowerConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new MeteorShowerPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

}
