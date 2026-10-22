package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraEntity;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class VacuumAttack implements HydraAttack {

    private final HydraService service;

    public VacuumAttack(HydraService service) {
        this.service = service;
    }

    private Location center;
    private long endTick;
    private long nextCoreTick;

    @Override
    public void start() {
        HydraConfig.VacuumSettings settings = service.config().getVacuum();
        HydraEntity hydra = service.hydra();
        center = HydraHead.RIGHT.location(hydra, service.config());
        center.setY(hydra.getLocation().getY() + 0.5);

        endTick = service.currentTick() + settings.getDurationTicks();
        nextCoreTick = service.currentTick() + 20;

        service.registerHandle(HydraFx.cloud(center, settings.getRadius(),
                WadaParticle.VOID.with().color(Palette.PURPLE), 12, settings.getDurationTicks(), service.viewers()));
        service.registerHandle(HydraFx.ring(center, settings.getCoreRadius(),
                WadaParticle.ELECTRIC.with().color(Palette.CYAN).size(0.6), 8, settings.getDurationTicks(), service.viewers()));
        service.playSound(center, Sound.BLOCK_PORTAL_AMBIENT, 2.5f, 0.7f);
        service.broadcastToast(SimulatorI18n.of(AlienI18n.HYDRA_VACUUM_TOAST));
    }

    @Override
    public boolean tick() {
        HydraConfig.VacuumSettings settings = service.config().getVacuum();
        long tick = service.currentTick();
        if (tick >= endTick) return false;

        for (Player player : service.alivePlayers()) {
            Vector offset = center.toVector().subtract(player.getLocation().toVector());
            offset.setY(0);
            double distance = offset.length();
            if (distance > settings.getRadius() || distance < 0.2) continue;

            Vector pull = offset.normalize().multiply(settings.getPullStrength());
            player.setVelocity(new Vector(pull.getX(), 0.04, pull.getZ()));
        }

        if (tick >= nextCoreTick) {
            nextCoreTick = tick + 20;
            for (Player player : service.alivePlayers()) {
                if (player.getLocation().distanceSquared(center) <= settings.getCoreRadius() * settings.getCoreRadius()) {
                    service.damagePlayer(player, settings.getCoreDamagePerSecond());
                }
            }
        }
        return true;
    }

}
