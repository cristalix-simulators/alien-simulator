package dev.matswuuu.simulator.alien.eggrescue;

import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

public class EggRescueArena extends EventArena<EggRescueMetadata> {

    public static final String TYPE = "egg-rescue";

    private final ObjectMapper objectMapper;
    private final EggRescueConfigModule configModule;

    public EggRescueArena(EventPlugin plugin,
                          ArenaData data,
                          ObjectMapper objectMapper,
                          EggRescueConfigModule configModule) {
        super(plugin, data, objectMapper);
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    @Override
    public void init() {
        registerModule(new EggRescueModule(this, objectMapper, configModule));
    }

}
