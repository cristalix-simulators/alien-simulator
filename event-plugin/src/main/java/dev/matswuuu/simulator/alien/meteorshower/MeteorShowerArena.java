package dev.matswuuu.simulator.alien.meteorshower;

import dev.matswuuu.simulator.alien.config.AlienEventConfigModule;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.arena.EventArena;
import lombok.Setter;
import org.bukkit.Location;
import ru.cristalix.core.multiarena.ArenaData;
import tools.jackson.databind.ObjectMapper;

public class MeteorShowerArena extends EventArena<MeteorShowerMetadata> {

    public static final String TYPE = "meteor-shower";

    private final ObjectMapper objectMapper;
    private final MeteorShowerConfigModule configModule;

    public MeteorShowerArena(EventPlugin plugin,
                             ArenaData data,
                             ObjectMapper objectMapper,
                             MeteorShowerConfigModule configModule) {
        super(plugin, data, objectMapper);
        this.objectMapper = objectMapper;
        this.configModule = configModule;
    }

    @Override
    public void init() {
        registerModule(new MeteorShowerModule(this, objectMapper, configModule));
    }

}
