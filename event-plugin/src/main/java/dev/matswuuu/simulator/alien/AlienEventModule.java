package dev.matswuuu.simulator.alien;

import dev.matswuuu.simulator.alien.config.AlienEventConfigModule;
import dev.matswuuu.simulator.alien.eggrescue.EggRescueArena;
import dev.matswuuu.simulator.alien.event.eggrescue.EggRescueMetadata;
import dev.matswuuu.simulator.alien.event.galacticboss.GalacticBossMetadata;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerMetadata;
import dev.matswuuu.simulator.alien.event.starexpedition.StarExpeditionMetadata;
import dev.matswuuu.simulator.alien.galacticboss.GalacticBossArena;
import dev.matswuuu.simulator.alien.meteorshower.MeteorShowerArena;
import dev.matswuuu.simulator.alien.player.AlienGlobalPlayerInitializer;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.event.EventModule;
import dev.matswuuu.simulator.event.EventPlugin;
import dev.matswuuu.simulator.event.player.GlobalPlayerInitializer;
import org.bukkit.plugin.Plugin;
import tools.jackson.databind.ObjectMapper;

public class AlienEventModule extends EventModule<AlienEventConfigModule> {

    public AlienEventModule(Plugin plugin,
                            ObjectMapper objectMapper,
                            AlienEventConfigModule configModule) {
        super(plugin, objectMapper, configModule);
    }

    @Override
    public GlobalPlayerInitializer getGlobalPlayerInitializer() {
        return new AlienGlobalPlayerInitializer(resourcePackService);
    }

    @Override
    protected void registerBeans() {
        super.registerBeans();
        eventService.registerArena(MeteorShowerMetadata.TYPE, arenaData ->
                new MeteorShowerArena(
                        (EventPlugin) plugin,
                        arenaData,
                        objectMapper,
                        configModule.requireConfigModule(MeteorShowerMetadata.TYPE)
                )
        );
        eventService.registerArena(StarExpeditionMetadata.TYPE, arenaData ->
                new StarExpeditionArena(
                        (EventPlugin) plugin,
                        arenaData,
                        objectMapper,
                        configModule.requireConfigModule(StarExpeditionMetadata.TYPE)
                )
        );
        eventService.registerArena(EggRescueMetadata.TYPE, arenaData ->
                new EggRescueArena(
                        (EventPlugin) plugin,
                        arenaData,
                        objectMapper,
                        configModule.requireConfigModule(EggRescueMetadata.TYPE)
                )
        );
        eventService.registerArena(GalacticBossMetadata.TYPE, arenaData ->
                new GalacticBossArena(
                        (EventPlugin) plugin,
                        arenaData,
                        objectMapper,
                        configModule.requireConfigModule(GalacticBossMetadata.TYPE)
                )
        );
    }

}
