package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.matswuuu.simulator.util.ModelDisplayUtils;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;

import java.util.concurrent.ThreadLocalRandom;

public class SummonParasitesAttack implements HydraAttack {

    private final HydraService service;

    public SummonParasitesAttack(HydraService service) {
        this.service = service;
    }

    @Override
    public void start() {
        HydraConfig.SummonSettings settings = service.config().getSummon();
        int count = ThreadLocalRandom.current().nextInt(
                settings.getMinCount(), Math.max(settings.getMinCount(), settings.getMaxCount()) + 1);
        Location base = service.hydra().getLocation();

        service.registerHandle(HydraFx.cloud(
                HydraHead.MID.location(service.hydra(), service.config()), 2,
                WadaParticle.ENCHANT.with().color(Palette.PURPLE), 5, 20, service.viewers()));
        service.playSound(base, Sound.ENTITY_WITHER_SPAWN, 1.5f, 1.8f);

        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2 / count) * i + ThreadLocalRandom.current().nextDouble(-0.3, 0.3);
            double radius = 3.5 + ThreadLocalRandom.current().nextDouble(1.5);
            Location spawn = base.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            spawnParasite(settings, spawn);
        }
        service.broadcastToast(SimulatorI18n.of(AlienI18n.HYDRA_PARASITES_TOAST));
    }

    private void spawnParasite(HydraConfig.SummonSettings settings, Location location) {
        Entity spawned = location.getWorld().spawnEntity(location, settings.getParasiteType());
        if (!(spawned instanceof LivingEntity parasite)) {
            spawned.remove();
            return;
        }
        if (settings.getParasiteMaxHealth() > 0) {
            parasite.getAttribute(Attribute.GENERIC_MAX_HEALTH).setBaseValue(settings.getParasiteMaxHealth());
            parasite.setHealth(settings.getParasiteMaxHealth());
        }
        if (settings.getParasiteDamage() > 0) {
            parasite.getAttribute(Attribute.GENERIC_ATTACK_DAMAGE).setBaseValue(settings.getParasiteDamage());
        }
        parasite.getAttribute(Attribute.GENERIC_MOVEMENT_SPEED).setBaseValue(settings.getParasiteMovementSpeed());
        parasite.setRemoveWhenFarAway(false);
        if (settings.getParasiteModel() != null) {
            ModelDisplayUtils.applyModel(parasite, settings.getParasiteModel());
        }
        service.trackParasite(parasite);
    }

    @Override
    public boolean tick() {
        return false;
    }

}
