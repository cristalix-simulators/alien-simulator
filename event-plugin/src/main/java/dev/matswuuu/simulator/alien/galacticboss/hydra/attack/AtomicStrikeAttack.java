package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public class AtomicStrikeAttack implements HydraAttack {

    private final HydraService service;
    private final HydraHead head;
    private final TargetStrategy strategy;

    public AtomicStrikeAttack(HydraService service, HydraHead head, TargetStrategy strategy) {
        this.service = service;
        this.head = head;
        this.strategy = strategy;
    }

    private Location impact;
    private long fireTick;

    @Override
    public void start() {
        HydraConfig.AtomicSettings settings = service.config().getAtomic();
        Location origin = head.location(service.hydra(), service.config());
        Player target = strategy.pickTarget(service, origin);
        if (target == null) return;

        impact = target.getLocation();
        fireTick = service.currentTick() + settings.getWarningTicks();

        service.registerHandle(HydraFx.ring(
                impact, settings.getRadius(),
                WadaParticle.CRIT.with().color(Palette.RED).size(0.7),
                8, settings.getWarningTicks(), service.viewers()));
        service.playSound(impact, Sound.BLOCK_NOTE_PLING, 2f, 0.6f);
    }

    @Override
    public boolean tick() {
        if (impact == null) return false;
        if (service.currentTick() < fireTick) return true;

        HydraConfig.AtomicSettings settings = service.config().getAtomic();
        HydraFx.explosion(impact, settings.getRadius(), service.viewers());
        service.playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 3f, 1f);

        for (Player player : service.alivePlayers()) {
            double distance = player.getLocation().distance(impact);
            if (distance > settings.getRadius()) continue;

            service.damagePlayer(player, settings.getDamage());
            Vector push = player.getLocation().toVector()
                    .subtract(impact.toVector())
                    .setY(0);
            if (push.lengthSquared() > 1.0E-4) {
                push.normalize().multiply(0.9).setY(0.4);
                player.setVelocity(push);
            }
        }
        return false;
    }

}
