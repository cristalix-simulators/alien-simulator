package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.alien.alien.config.AlienDefinition;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayer;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.game.aura.config.AuraDefinition;
import dev.matswuuu.simulator.game.pet.config.PetDefinition;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload;
import dev.matswuuu.simulator.glossary.GlossaryMenuPayload.ObjectData;
import dev.matswuuu.simulator.rare.HasRarityDefinition;
import dev.matswuuu.simulator.util.LazyLoadingUtils;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class GlossaryMenu {

    private static final String PET_CATEGORY = "pet";
    private static final String AURA_CATEGORY = "aura";
    private static final String ALIEN_CATEGORY = "alien";
    private static final int PAGE_SIZE = 50;

    private static final Map<String, String> CATEGORIES = createCategories();

    private static Map<String, String> createCategories() {
        Map<String, String> categories = new LinkedHashMap<>();
        categories.put(PET_CATEGORY, "Питомцы");
        categories.put(AURA_CATEGORY, "Ауры");
        categories.put(ALIEN_CATEGORY, "Инопланетяне");
        return categories;
    }

    private final GameObjectService gameObjectService;
    private final MessageService messageService;

    public GlossaryMenu(GameObjectService gameObjectService, MessageService messageService) {
        this.gameObjectService = gameObjectService;
        this.messageService = messageService;

        messageService.registerListener(
                GlossaryMenuPayload.REQUEST_GLOSSARY_MENU, GlossaryMenuPayload.class,
                this::loadItems
        );
    }

    private String getLocation(GameObjectDefinition<?> definition) {
        return "";
    }

    public void open(Player player) {
        GlossaryMenuPayload payload = new GlossaryMenuPayload();
        payload.setCategories(CATEGORIES);
        messageService.send(player, GlossaryMenuPayload.OPEN_GLOSSARY_MENU, payload);
    }

    public void loadItems(Player player, GlossaryMenuPayload payload) {
        AlienSimulatorPlayer simulatorPlayer = player.getBungeePlayer();
        String category = payload.getCategory();
        int offset = payload.getOffset();

        List<GameObjectDefinition<?>> definitions = getCategoryDefinitions(category);
        List<ObjectData> batch = new ArrayList<>();
        for (GameObjectDefinition<?> definition : LazyLoadingUtils.getBatch(definitions, PAGE_SIZE, offset)) {
            ObjectData data = new ObjectData();
            data.setName(definition.getName());
            data.setDisplayName(definition.getDisplayName());
            data.setRarity(definition instanceof HasRarityDefinition
                    ? ((HasRarityDefinition) definition).getRarity() : null);
            data.setLocation(getLocation(definition));
            data.setAvailable(isAvailable(simulatorPlayer, definition));
            batch.add(data);
        }

        GlossaryMenuPayload response = new GlossaryMenuPayload();
        response.setTotal(definitions.size());
        response.setObjects(batch);
        messageService.send(player, GlossaryMenuPayload.RESPONSE_GLOSSARY_MENU, response);
    }

    private List<GameObjectDefinition<?>> getCategoryDefinitions(String category) {
        List<GameObjectDefinition<?>> definitions = new ArrayList<>();
        switch (category) {
            case PET_CATEGORY:
                definitions.addAll(gameObjectService.getAllDefinitions(PetDefinition.class));
                break;
            case AURA_CATEGORY:
                definitions.addAll(gameObjectService.getAllDefinitions(AuraDefinition.class));
                break;
            case ALIEN_CATEGORY:
                definitions.addAll(gameObjectService.getAllDefinitions(AlienDefinition.class));
                break;
            default:
                throw new IllegalArgumentException("Unknown glossary category: " + category);
        }
        return definitions;
    }

    private boolean isAvailable(AlienSimulatorPlayer player, GameObjectDefinition<?> definition) {
        return true;
    }

}
