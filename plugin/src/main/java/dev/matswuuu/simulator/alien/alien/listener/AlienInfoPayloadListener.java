package dev.matswuuu.simulator.alien.alien.listener;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.EvolutionCleanser;
import dev.matswuuu.simulator.alien.alien.EvolutionSelector;
import dev.matswuuu.simulator.alien.alien.config.AlienEvolutionDefinition;
import dev.matswuuu.simulator.alien.incubator.slot.AlienInfoPayload;
import dev.matswuuu.simulator.alien.mine.config.evolite.EvoliteDefinition;
import dev.matswuuu.simulator.alien.ore.Evolite;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.player.SimulatorPlayerInventory;
import dev.matswuuu.simulator.rare.Rarity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public class AlienInfoPayloadListener implements PayloadListener<AlienInfoPayload> {

    private final AlienService alienService;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    public AlienInfoPayloadListener(AlienService alienService,
                                    GameObjectService gameObjectService,
                                    MessageService messageService) {
        this.alienService = alienService;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienInfoPayload.REQUEST;
    }

    @Override
    public void onMessage(@NotNull Player player, AlienInfoPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        SimulatorPlayerInventory inventory = simulatorPlayer.getInventory();

        payload.setDisplayEvolites(gameObjectService.getAllDefinitions(EvoliteDefinition.class).stream()
                .map(gameObjectService::<EvoliteDefinition, Evolite>create)
                .collect(Collectors.toSet()));
        payload.setPlayerEvolites(inventory.getItems(Evolite.class));
        payload.setEvolutions(Arrays.stream(Rarity.values())
                .collect(Collectors.toMap(Function.identity(), alienService::getEvolutions)));
        payload.setEvolutionSelector(inventory.<EvolutionSelector>getItem("evolution-selector").orElse(null));
        payload.setEvolutionCleanser(inventory.<EvolutionCleanser>getItem("evolution-cleanser").orElse(null));
        messageService.send(player, AlienInfoPayload.RESPONSE, payload);
    }

}
