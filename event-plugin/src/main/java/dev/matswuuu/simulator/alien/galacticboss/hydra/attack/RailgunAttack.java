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

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class RailgunAttack implements HydraAttack {

    private final HydraService service;
    private final HydraHead head;

    public RailgunAttack(HydraService service, HydraHead head) {
        this.service = service;
        this.head = head;
    }

    private Location from;
    private Location to;
    private long fireTick;

    @Override
    public void start() {
        HydraConfig.RailgunSettings settings = service.config().getRailgun();
        List<Player> players = service.alivePlayers();
        if (players.isEmpty()) return;

        from = head.location(service.hydra(), service.config());
        Player aim = players.get(ThreadLocalRandom.current().nextInt(players.size()));
        Vector direction = aim.getLocation().add(0, 1, 0).toVector().subtract(from.toVector());
        if (direction.lengthSquared() < 1.0E-4) return;
        direction.normalize();

        to = from.clone().add(direction.multiply(settings.getRange()));
        fireTick = service.currentTick() + settings.getWarningTicks();

        service.registerHandle(HydraFx.beamLine(
                from, to,
                WadaParticle.DUST.with().color(Palette.RED).size(0.45),
                4, settings.getWarningTicks(), service.viewers()));
        service.playSound(from, Sound.BLOCK_NOTE_PLING, 2f, 1.6f);
    }

    @Override
    public boolean tick() {
        if (from == null || to == null) return false;
        if (service.currentTick() < fireTick) return true;

        HydraConfig.RailgunSettings settings = service.config().getRailgun();
        HydraFx.flashBeam(from, to, WadaParticle.ELECTRIC.with().color(Palette.CYAN).size(0.7), service.viewers());
        service.playSound(from, Sound.ENTITY_GUARDIAN_ATTACK, 3f, 1.4f);

        for (Player player : service.alivePlayers()) {
            double distance = HydraFx.distanceToSegment(
                    player.getLocation().add(0, 1, 0).toVector(),
                    from.toVector(), to.toVector());
            if (distance <= settings.getWidth() / 2) {
                service.damagePlayer(player, settings.getDamage());
            }
        }
        return false;
    }

}
