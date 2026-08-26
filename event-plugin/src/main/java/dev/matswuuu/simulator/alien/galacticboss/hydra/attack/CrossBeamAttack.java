package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.ParticleEffect;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class CrossBeamAttack implements HydraAttack {

    private final HydraService service;

    public CrossBeamAttack(HydraService service) {
        this.service = service;
    }

    private Vector axisAFrom;
    private Vector axisATo;
    private Vector axisBFrom;
    private Vector axisBTo;
    private long fireATick;
    private long fireBTick;
    private boolean firedA;
    private boolean firedB;

    @Override
    public void start() {
        HydraConfig.CrossBeamSettings settings = service.config().getCrossBeam();
        Location baseA = HydraHead.LEFT.location(service.hydra(), service.config());
        Location baseB = HydraHead.RIGHT.location(service.hydra(), service.config());

        double yaw = Math.toRadians(service.hydra().getLocation().getYaw());
        Vector forward = new Vector(-Math.sin(yaw), 0, Math.cos(yaw));
        Vector side = new Vector(Math.cos(yaw), 0, -Math.sin(yaw));

        double half = settings.getRange() / 2;
        axisAFrom = baseB.toVector().subtract(side.clone().multiply(half));
        axisATo = baseB.toVector().add(side.clone().multiply(half));
        axisBFrom = baseA.toVector().subtract(forward.clone().multiply(half));
        axisBTo = baseA.toVector().add(forward.clone().multiply(half));

        long tick = service.currentTick();
        fireATick = tick + settings.getWarningTicks();
        fireBTick = fireATick + settings.getBeamPauseTicks();

        service.registerHandle(HydraFx.beamLine(axisAFrom.toLocation(baseA.getWorld()), axisATo.toLocation(baseA.getWorld()),
                WadaParticle.DUST.with().color(Palette.ORANGE).size(0.45),
                5, settings.getWarningTicks(), service.viewers()));
        service.registerHandle(HydraFx.beamLine(axisBFrom.toLocation(baseA.getWorld()), axisBTo.toLocation(baseA.getWorld()),
                WadaParticle.DUST.with().color(Palette.PURPLE).size(0.45),
                5, settings.getWarningTicks() + settings.getBeamPauseTicks(), service.viewers()));
    }

    @Override
    public boolean tick() {
        HydraConfig.CrossBeamSettings settings = service.config().getCrossBeam();
        long tick = service.currentTick();

        if (!firedA && tick >= fireATick) {
            fireBeam(axisAFrom, axisATo, WadaParticle.ELECTRIC.with().color(Palette.ORANGE).size(0.7), settings);
            firedA = true;
        }
        if (firedA && !firedB && tick >= fireBTick) {
            fireBeam(axisBFrom, axisBTo, WadaParticle.VOID.with().color(Palette.PURPLE).size(0.7), settings);
            firedB = true;
            return true;
        }
        return !firedB;
    }

    private void fireBeam(Vector fromVec, Vector toVec, ParticleEffect flashEffect, HydraConfig.CrossBeamSettings settings) {
        Location from = fromVec.toLocation(service.hydra().getLocation().getWorld());
        Location to = toVec.toLocation(from.getWorld());
        HydraFx.flashBeam(from, to, flashEffect, service.viewers());
        service.playSound(from, Sound.ENTITY_GUARDIAN_ATTACK, 3f, 0.8f);

        for (Player player : service.alivePlayers()) {
            double distance = HydraFx.distanceToSegment(
                    player.getLocation().add(0, 1, 0).toVector(), fromVec, toVec);
            if (distance <= settings.getWidth() / 2) {
                service.damagePlayer(player, settings.getDamage());
            }
        }
    }

}
