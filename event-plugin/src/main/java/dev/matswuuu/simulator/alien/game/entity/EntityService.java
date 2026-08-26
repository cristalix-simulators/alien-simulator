package dev.matswuuu.simulator.alien.game.entity;

import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.alien.game.entity.config.EntityConfig;
import dev.matswuuu.simulator.alien.game.entity.config.RespawnableEntityDefinition;
import dev.matswuuu.simulator.event.world.EventWorldService;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

public class EntityService {

    private final EventWorldService worldService;
    private final ConfigSupplier<EntityConfig> entityConfig;
    private final List<SpawnedEntity> entities = new ArrayList<>();

    public EntityService(EventWorldService worldService,
                         ConfigSupplier<EntityConfig> entityConfig) {
        this.worldService = worldService;
        this.entityConfig = entityConfig;
    }

    public Optional<RespawnableEntityDefinition> getEntityDefinition(String entityId) {
        return entityConfig.get().getEntities().stream()
                .filter(entityDefinition -> entityDefinition.getId().equalsIgnoreCase(entityId))
                .findFirst();
    }

    private Entity spawnEntity(RespawnableEntityDefinition definition, Location location) {
        if (ThreadLocalRandom.current().nextDouble() >= definition.getProbability()) return null;

        Entity entity = location.getWorld().spawnEntity(location, definition.getType());
        applyAttributes(entity, definition);
        return entity;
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

    public void tickRespawns() {
        long now = System.currentTimeMillis();
        for (SpawnedEntity spawned : entities) {
            Entity entity = spawned.entity;
            if (entity != null && entity.isValid() && !entity.isDead()) continue;

            if (spawned.nextSpawnTime > 0) {
                if (now < spawned.nextSpawnTime) continue;
                spawned.nextSpawnTime = 0;
            }

            spawned.entity = spawnEntity(spawned.definition, spawned.spawnLocation);
            if (spawned.entity == null) {
                long interval = spawned.definition.getRespawnInterval().toMillis();
                if (interval > 0) {
                    spawned.nextSpawnTime = now + interval;
                }
            }
        }
    }

    public void spawnAll() {
        for (RespawnableEntityDefinition definition : entityConfig.get().getEntities()) {
            String pointName = definition.getName();
            worldService.getWorlds().stream()
                    .flatMap(eventWorld -> eventWorld.getMap().getPoints(pointName).stream())
                    .forEach(point -> entities.add(new SpawnedEntity(definition, point.getAdjustedLocation())));
        }
    }

    public void despawnAll() {
        for (SpawnedEntity spawned : entities) {
            Entity entity = spawned.entity;
            if (entity == null || !entity.isValid() || entity.isDead()) continue;

            entity.remove();
        }
        entities.clear();
    }

    private static class SpawnedEntity {

        final RespawnableEntityDefinition definition;
        final Location spawnLocation;
        Entity entity;
        long nextSpawnTime;

        SpawnedEntity(RespawnableEntityDefinition definition,
                      Location spawnLocation) {
            this.definition = definition;
            this.spawnLocation = spawnLocation;
            this.entity = null;
            this.nextSpawnTime = 0;
        }

    }

}
