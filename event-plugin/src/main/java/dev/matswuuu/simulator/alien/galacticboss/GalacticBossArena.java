package dev.matswuuu.simulator.alien.galacticboss;

import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

public class GalacticBossArena extends EventArena {

    public static final String TYPE = "galactic-boss";

    private final ObjectMapper objectMapper;
    private final GalacticBossConfigModule configModule;

    public GalacticBossArena(EventPlugin plugin,
                             ArenaData data,
                             ObjectMapper objectMapper,
                             GalacticBossConfigModule configModule) {
        super(plugin, data);
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    @Override
    public void init() {
        registerModule(new GalacticBossModule(this, objectMapper, configModule));
    }

}
