package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.message.PayloadListener;
import dev.matswuuu.simulator.alien.alien.AlienService;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.glossary.GlossaryMenu;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.player.SimulatorPlayer;
import dev.matswuuu.simulator.rare.Rarity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.List;

public class AlienGlossaryItemsPayloadListener implements PayloadListener<GlossaryMenuPayload> {

    private final GlossaryMenu glossaryMenu;
    private final GameObjectService gameObjectService;
    private final MessageService messageService;
    private final AlienService alienService;

    public AlienGlossaryItemsPayloadListener(GlossaryMenu glossaryMenu,
                                             GameObjectService gameObjectService,
                                             MessageService messageService,
                                             AlienService alienService) {
        this.glossaryMenu = glossaryMenu;
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;
        this.alienService = alienService;
    }

    @Override
    public @NotNull String getChannel() {
        return AlienGlossaryMenuPayload.REQUEST_ALIEN_GLOSSARY;
    }

    @Override
    public void onMessage(@NotNull Player player, @NonNull GlossaryMenuPayload payload) {
        SimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String category = payload.getCategory();

        List<ObjectData> baseItems = glossaryMenu.buildItems(simulatorPlayer, category, payload.getOffset());
        List<AlienGlossaryMenuPayload.AlienObjectData> alienItems = new ArrayList<>(baseItems.size());
        for (ObjectData base : baseItems) {
            alienItems.add(toAlien(base));
        }

        AlienGlossaryMenuPayload response = new AlienGlossaryMenuPayload();
        response.setTotal(glossaryMenu.countItems(category));
        response.setAlienObjects(alienItems);
        messageService.send(player, AlienGlossaryMenuPayload.RESPONSE_ALIEN_GLOSSARY, response);
    }

    private AlienGlossaryMenuPayload.AlienObjectData toAlien(ObjectData base) {
        AlienGlossaryMenuPayload.AlienObjectData alien = new AlienGlossaryMenuPayload.AlienObjectData();
        alien.setName(base.getName());
        alien.setDisplayName(base.getDisplayName());
        alien.setDisplay(base.getDisplay());
        alien.setRarity(base.getRarity());
        alien.setStats(base.getStats());
        alien.setLocation(base.getLocation());
        alien.setAvailable(base.isAvailable());

        AlienDefinition definition = (AlienDefinition) gameObjectService.requireDefinition(base.getName());
        Rarity rarity = definition.getRarity();
        alien.setProductionAmount(definition.getProductionAmount());
        alien.setMaxTier(alienService.getMaxTier());
        alien.setMaxEvolutions(alienService.getEvolutionsRange(rarity).getMax());
        return alien;
    }

}
