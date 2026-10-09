package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

public class MeteorShowerArena extends EventArena<MeteorShowerMetadata> {

    private final MeteorShowerConfigModule configModule;

    public MeteorShowerArena(EventPlugin plugin,
                             ArenaData data,
                             ObjectMapper objectMapper,
                             MeteorShowerConfigModule configModule) {
        super(plugin, data, objectMapper);
        this.configModule = configModule;
    }

    @Override
    public void init() {
        registerModule(new MeteorShowerModule(this, objectMapper, configModule));
    }

}
