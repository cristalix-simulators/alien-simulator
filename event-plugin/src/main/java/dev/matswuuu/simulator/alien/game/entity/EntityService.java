package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import dev.matswuuu.simulator.event.world.EventWorld;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.*;

public class EntityService {

    private final EventWorldService worldService;
    private final Map<String, RespawnableEntityDefinition> definitions = new LinkedHashMap<>();
    private final List<SpawnedEntity> entities = new ArrayList<>();

    public EntityService(EventWorldService worldService,
                         ConfigSupplier<EntityConfig> entityConfig) {
        this.worldService = worldService;
        init(entityConfig.get());
    }

    private void init(EntityConfig config) {
        for (RespawnableEntityDefinition definition : config.getEntities()) {
            definitions.put(definition.getId(), definition);
        }
        spawnAll();
    }

    private void spawnAll() {
        for (RespawnableEntityDefinition definition : definitions.values()) {
            List<WorldPoint> points = resolvePoints(definition.getSpawnPoint());
            for (WorldPoint point : points) {
                spawnEntity(definition, point.getLocation());
            }
        }
    }

    private void spawnEntity(RespawnableEntityDefinition definition, Location location) {
        Entity entity = location.getWorld().spawnEntity(location, definition.getType());
        applyAttributes(entity, definition);
        entities.add(new SpawnedEntity(entity, definition, location));
    }

    private void applyAttributes(Entity entity, RespawnableEntityDefinition definition) {
        if (!(entity instanceof LivingEntity living)) return;

        if (definition.getMaxHealth() > 0) {
            living.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(definition.getMaxHealth());
            living.setHealth(definition.getMaxHealth());
        }
        if (definition.getDamage() > 0) {
            living.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE).setBaseValue(definition.getDamage());
        }
        living.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED).setBaseValue(definition.getMovementSpeed());
        living.getAttribute(Attribute.GENERIC_KNOCKBACK_RESISTANCE).setBaseValue(definition.getKnockbackResistance());
        living.setRemoveWhenFarAway(false);

        if (definition.getModelDisplay() != null) {
            ModelDisplayUtils.applyModel(entity, definition.getModelDisplay());
        }
    }

    private List<WorldPoint> resolvePoints(String pointName) {
        List<WorldPoint> result = new ArrayList<>();
        for (EventWorld eventWorld : worldService.getWorlds()) {
            BaseWorld map = eventWorld.getMap();
            result.addAll(map.getPoints(pointName));
        }
        return result;
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();
        entities.forEach(spawned -> {
            if (spawned.nextSpawnTime > 0 && now >= spawned.nextSpawnTime) {
                spawnEntity(spawned.definition, spawned.spawnLocation);
                spawned.nextSpawnTime = 0;
            }
        });
        entities.removeIf(spawned -> {
            Entity entity = spawned.entity;
            if (entity.isDead() || !entity.isValid()) {
                long interval = spawned.definition.getRespawnInterval().toMillis();
                if (interval > 0) {
                    spawned.nextSpawnTime = System.currentTimeMillis() + interval;
                } else {
                    spawnEntity(spawned.definition, spawned.spawnLocation);
                }
                return true;
            }
            return false;
        });
    }

    public void despawnAll() {
        for (SpawnedEntity spawned : entities) {
            Entity entity = spawned.entity;
            if (entity.isValid() && !entity.isDead()) {
                entity.remove();
            }
        }
        entities.clear();
    }

    private static class SpawnedEntity {

        final Entity entity;
        final RespawnableEntityDefinition definition;
        final Location spawnLocation;
        long nextSpawnTime;

        SpawnedEntity(Entity entity,
                      RespawnableEntityDefinition definition,
                      Location spawnLocation) {
            this.entity = entity;
            this.definition = definition;
            this.spawnLocation = spawnLocation;
            this.nextSpawnTime = 0;
        }

    }

}
