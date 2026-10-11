package dev.matswuuu.simulator.alien.starexpedition.tower;

import dev.matswuuu.config.ConfigSupplier;
// Known, deliberate coupling: an arena-agnostic FX helper would belong in a shared package, but
// extracting one is a refactor of the shipped galactic-boss event, which shares this helper.
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.starexpedition.StarExpeditionArena;
import dev.matswuuu.simulator.alien.starexpedition.player.StarExpeditionPlayer;
import dev.matswuuu.simulator.alien.starexpedition.tower.config.TowerConfig;
import dev.matswuuu.simulator.event.arena.GameState;
import dev.matswuuu.simulator.event.lifecycle.EventLifecycleService;
import dev.matswuuu.simulator.event.player.EventPlayer;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.simulator.util.WorldUtils;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.alert.data.ToastMessage;
import gg.cristalix.wada.component.healthdisplay.data.HealthDisplay;
import gg.cristalix.wada.component.healthdisplay.data.HealthDisplayFlag;
import lombok.Getter;
import net.minecraft.server.v1_12_R1.EntityLiving;
import net.minecraft.server.v1_12_R1.GenericAttributes;
import net.minecraft.server.v1_12_R1.IAttribute;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.craftbukkit.v1_12_R1.entity.CraftEntity;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import ru.cristalix.core.util.UtilEntity;

import java.util.UUID;

public class TowerService {

    private static final long END_DELAY_TICKS = 100L;

    private final StarExpeditionArena arena;
    private final EventWorldService worldService;
    private final EventLifecycleService lifecycleService;
    private final ConfigSupplier<TowerConfig> towerConfig;
    private final AlienSpawnServiceRef alienSpawnService;

    @Getter
    private EntityTower tower;
    private boolean fallen;

    @FunctionalInterface
    public interface AlienSpawnServiceRef {
        void despawnAll();
    }

    public TowerService(StarExpeditionArena arena,
                        EventWorldService worldService,
                        EventLifecycleService lifecycleService,
                        ConfigSupplier<TowerConfig> towerConfig,
                        AlienSpawnServiceRef alienSpawnService) {
        this.arena = arena;
        this.worldService = worldService;
        this.lifecycleService = lifecycleService;
        this.towerConfig = towerConfig;
        this.alienSpawnService = alienSpawnService;

        init();
    }

    private void init() {
        TowerConfig config = towerConfig.get();
        spawnTower(config);

        HealthDisplay healthDisplay = HealthDisplay.builder()
                .flags(
                        HealthDisplayFlag.HEALTH,
                        HealthDisplayFlag.MAX_HEALTH,
                        HealthDisplayFlag.CHANGE_COLOR_BY_HEALTH,
                        HealthDisplayFlag.SHOW_ONLY_MOBS_HEALTH
                )
                .build();
        Wada.get().getHealthDisplayManager().enable(healthDisplay);
    }

    private void spawnTower(TowerConfig config) {
        Location location = worldService.requireLocation(config.getSpawnPoint());
        var world = WorldUtils.getNMSWorld(location);

        this.tower = new EntityTower(world);
        UtilEntity.setHitboxSize(tower, config.getWidth(), config.getHeight());
        tower.getAttributeInstance(GenericAttributes.maxHealth).setValue(config.getMaxHealth());
        tower.setHealth(config.getMaxHealth());
        ModelDisplayUtils.applyModel(tower, config.getModelDisplay());
    }

    public boolean isTower(UUID id) {
        return tower.getUniqueID().equals(id);
    }

    public void tick() {
        if (fallen || arena.getGameState() != GameState.STARTED) {
            return;
        }

        if (!tower.isAlive()) {
            onTowerDeath();
        }
    }

    public void onTowerDeath() {
        if (fallen) {
            return;
        }
        fallen = true;

        // Exactly one call, and it must be delayed: end() is not idempotent, so calling it here as
        // well would show two end screens and write the reward payload twice, paying everyone twice.
        arena.getContext().after(END_DELAY_TICKS, _ -> lifecycleService.end());

        HydraFx.explosion(tower.getLocation(), 6, arena.getPlayers());
        playSound(tower.getLocation());

        // From here on everything is cosmetic: the score is already banked and the round is already
        // scheduled to end, so a failure below costs a flash rather than a player's points.
        alienSpawnService.despawnAll();
        tower.die();
    }

    private void playSound(Location location) {
        for (Player player : arena.getPlayers()) {
            player.playSound(location, Sound.ENTITY_WITHER_DEATH, 3f, 1f);
        }
    }

    public void broadcastToast(String message) {
        ToastMessage toast = ToastMessage.builder()
                .message(message)
                .build();
        for (Player player : arena.getPlayers()) {
            Wada.get().getAlertManager().sendToastMessage(toast, player);
        }
    }

}
