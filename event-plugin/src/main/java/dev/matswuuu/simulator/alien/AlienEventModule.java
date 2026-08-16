package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.alien.config.AlienEventConfigModule;
import dev.matswuuu.simulator.alien.meteorshower.MeteorShowerArena;
import dev.matswuuu.simulator.alien.meteorshower.MeteorShowerConfigModule;
import dev.matswuuu.simulator.event.EventModule;
import dev.matswuuu.simulator.event.EventPlugin;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

public class AlienEventModule extends EventModule<AlienEventConfigModule> {

    public AlienEventModule(Plugin plugin,
                            ObjectMapper objectMapper,
                            AlienEventConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        eventService.registerArena(MeteorShowerArena.TYPE, arenaData ->
                new MeteorShowerArena(
                        (EventPlugin) plugin,
                        arenaData,
                        objectMapper,
                        configModule.requireConfigModule(MeteorShowerArena.TYPE)
                )
        );
    }

}
