package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.simulator.ArenaModule;
import tools.jackson.databind.ObjectMapper;

public class MeteorShowerModule extends ArenaModule<MeteorShowerConfigModule, MeteorShowerArena> {

    public MeteorShowerModule(MeteorShowerArena arena,
                              ObjectMapper objectMapper,
                              MeteorShowerConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

}
