package dev.matswuuu.simulator.alien.glossary;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.egg.config.AlienEggDefinition;
import dev.matswuuu.simulator.alien.shop.config.ShopCategoryDefinition;
import dev.matswuuu.simulator.alien.shop.config.ShopConfig;
import dev.matswuuu.simulator.alien.shop.config.ShopDefinition;
import dev.matswuuu.simulator.alien.shop.config.ShopProductDefinition;
import dev.matswuuu.simulator.game.GameObjectDefinition;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.glossary.GlossaryDetailsProvider;
import dev.matswuuu.simulator.glossary.GlossaryObjectDetails;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.flexiblenpc.common.FlexibleNPC;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

public class EggShopDetailsProvider implements GlossaryDetailsProvider {

    private final Map<String, GlossaryObjectDetails> details = new HashMap<>();

    public EggShopDetailsProvider(GameObjectService gameObjectService,
                                  ConfigSupplier<ShopConfig> shopConfig,
                                  SimulatorWorldService worldService) {
        for (ShopDefinition shopDefinition : shopConfig.get().getShops()) {
            String worldId = findEggShopWorldId(worldService, shopDefinition.getId());

            for (ShopCategoryDefinition categoryDefinition : shopDefinition.getCategories()) {
                for (ShopProductDefinition productDefinition : categoryDefinition.getProducts()) {
                    GameObjectDefinition<?> definition = gameObjectService.requireDefinition(productDefinition.getName());
                    GlossaryObjectDetails objectDetails = GlossaryObjectDetails.builder()
                            .worldId(worldId)
                            .build();
                    details.putIfAbsent(definition.getName(), objectDetails);

                    if (definition instanceof AlienEggDefinition eggDefinition) {
                        details.putIfAbsent(eggDefinition.getAlienId(), objectDetails);
                    }
                }
            }
        }
    }

    private String findEggShopWorldId(SimulatorWorldService worldService, String shopId) {
        for (FlexibleNPC npc : Wada.get().getFlexibleNPCManager().getNpcById().values()) {
            if (!shopId.equals(npc.getMetadata("shop"))) continue;

            World world = npc.getLocation().getWorld();
            return worldService.getWorld(world)
                    .map(SimulatorWorld::getId)
                    .orElseThrow();
        }
        return null;
    }

    @Override
    public Map<String, GlossaryObjectDetails> getDetails() {
        return details;
    }

}
