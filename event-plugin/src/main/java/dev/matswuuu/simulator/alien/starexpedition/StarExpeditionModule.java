package dev.matswuuu.simulator.alien.starexpedition;

import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayerInitializer;
import dev.matswuuu.simulator.event.ArenaModule;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import tools.jackson.databind.ObjectMapper;

public class StarExpeditionModule extends ArenaModule<StarExpeditionConfigModule, StarExpeditionArena> {

    public StarExpeditionModule(StarExpeditionArena arena,
                                ObjectMapper objectMapper,
                                StarExpeditionConfigModule configModule) {
        super(arena, objectMapper, configModule);
    }

    @Override
    protected EventPlayerInitializer<?> getPlayerInitializer() {
        return new StarExpeditionPlayerInitializer(
                worldService,
                resourcePackService,
                visualObjectService
        );
    }

}
