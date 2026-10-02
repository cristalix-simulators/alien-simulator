package dev.matswuuu.simulator.alien.meteorshower.player;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.event.meteorshower.MeteorShowerPlayerMetadata;
import dev.matswuuu.simulator.alien.meteorshower.ore.config.OreConfig;
import dev.matswuuu.simulator.alien.ore.OrePickaxe;
import dev.matswuuu.simulator.alien.player.AlienSimulatorPlayerInitializer;
import dev.matswuuu.simulator.event.EventPlayerMetadata;
import dev.matswuuu.simulator.event.player.EventPlayerInitializer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.resourcepack.ResourcePackService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.display.item.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class MeteorShowerPlayerInitializer extends EventPlayerInitializer<MeteorShowerPlayer> {

    private final GameObjectService gameObjectService;
    private final ConfigSupplier<OreConfig> oreConfig;

    public MeteorShowerPlayerInitializer(EventWorldService worldService,
                                         ResourcePackService resourcePackService,
                                         VisualObjectService visualObjectService,
                                         GameObjectService gameObjectService,
                                         ConfigSupplier<OreConfig> oreConfig) {
        super(AlienSimulatorPlayerInitializer.BIND_CATEGORY, worldService, resourcePackService, visualObjectService);
        this.gameObjectService = gameObjectService;
        this.oreConfig = oreConfig;
    }

    @Override
    public MeteorShowerPlayer createPlayer(UUID playerId) {
        return new MeteorShowerPlayer(playerId);
    }

    @Override
    public EventPlayerMetadata getPlayerMetadata(Player player) {
        MeteorShowerPlayerMetadata playerMetadata = new MeteorShowerPlayerMetadata();
        playerMetadata.setBaseFrom(player);
        return playerMetadata;
    }

    @Override
    public void initializePlayer(MeteorShowerPlayer eventPlayer) {
        super.initializePlayer(eventPlayer);

        MeteorShowerPlayerMetadata playerMetadata = eventPlayer.getMetadata();
        String pickaxeName = playerMetadata.getPickaxe() == null
                ? oreConfig.get().getDefaultPickaxe()
                : playerMetadata.getPickaxe();
        OrePickaxe pickaxe = gameObjectService.create(pickaxeName);
        eventPlayer.setPickaxe(pickaxe);

        Player player = eventPlayer.getPlayer();
        ItemStack itemStack = ((ItemDisplay) pickaxe.getDisplay()).getItem();
        for (int i = 0; i < 9; i++) {
            player.getInventory().setItem(i, itemStack);
        }
    }

}
