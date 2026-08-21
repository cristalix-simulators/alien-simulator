package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

public class StarExpeditionArena extends EventArena<StarExpeditionMetadata> {

    public static final String TYPE = "star-expedition";

    private final ObjectMapper objectMapper;
    private final StarExpeditionConfigModule configModule;

    public StarExpeditionArena(EventPlugin plugin,
                               ArenaData data,
                               ObjectMapper objectMapper,
                               StarExpeditionConfigModule configModule) {
        super(plugin, data, objectMapper);
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    @Override
    public void init() {
        registerModule(new StarExpeditionModule(this, objectMapper, configModule));
    }

}
