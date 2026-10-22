package dev.matswuuu.simulator.alien.galacticboss.hydra.attack;

import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraFx;
import dev.matswuuu.simulator.alien.galacticboss.hydra.HydraService;
import dev.matswuuu.simulator.alien.galacticboss.hydra.config.HydraConfig;
import dev.matswuuu.simulator.alien.i18n.AlienI18n;
import dev.matswuuu.simulator.i18n.SimulatorI18n;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.ParticleHandle;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class MissileBarrageAttack implements HydraAttack {

    private final HydraService service;

    public MissileBarrageAttack(HydraService service) {
        this.service = service;
    }

    private final List<Missile> missiles = new ArrayList<>();
    private int launchedCount;
    private int totalCount;
    private long nextLaunchTick;

    @Override
    public void start() {
        HydraConfig.MissileSettings settings = service.config().getMissile();
        List<Player> players = service.alivePlayers();
        if (players.isEmpty()) return;

        totalCount = ThreadLocalRandom.current().nextInt(
                settings.getMinCount(), Math.max(settings.getMinCount(), settings.getMaxCount()) + 1);
        nextLaunchTick = service.currentTick();

        for (int i = 0; i < totalCount; i++) {
            Player target = players.get(i % players.size());
            missiles.add(new Missile(target));
        }
        service.broadcastToast(SimulatorI18n.of(AlienI18n.HYDRA_MISSILES_TOAST));
        service.playSound(service.hydra().getLocation(), Sound.ENTITY_TNT_PRIMED, 2f, 1.2f);
    }

    @Override
    public boolean tick() {
        HydraConfig.MissileSettings settings = service.config().getMissile();
        if (launchedCount < totalCount && service.currentTick() >= nextLaunchTick) {
            missiles.get(launchedCount).launch();
            launchedCount++;
            nextLaunchTick = service.currentTick() + settings.getLaunchIntervalTicks();
        }

        missiles.removeIf(missile -> missile.launched && !missile.step());

        if (launchedCount >= totalCount && missiles.stream().noneMatch(missile -> missile.launched)) {
            missiles.forEach(Missile::cleanup);
            return false;
        }
        return true;
    }

    private class Missile {

        private final Player target;
        private final Vector position = new Vector();
        private final Vector direction = new Vector();

        private ArmorStand carrier;
        private ParticleHandle trailHandle;
        private boolean launched;
        private long expireTick;

        private Missile(Player target) {
            this.target = target;
        }

        private void launch() {
            Location origin = HydraHead.LEFT.location(service.hydra(), service.config());
            position.copy(origin.toVector());
            direction.copy(new Vector(
                    ThreadLocalRandom.current().nextDouble(-0.4, 0.4),
                    0.9,
                    ThreadLocalRandom.current().nextDouble(-0.4, 0.4))).normalize();
            expireTick = service.currentTick() + service.config().getMissile().getLifetimeTicks();
            launched = true;

            carrier = origin.getWorld().spawn(origin, ArmorStand.class, stand -> {
                stand.setVisible(false);
                stand.setGravity(false);
                stand.setMarker(true);
                stand.setSmall(true);
                stand.setInvulnerable(true);
                stand.setCanMove(false);
                stand.setCanTick(false);
            });
            trailHandle = HydraFx.particles().trail(
                    WadaParticle.SPARKS.with().color(Palette.ORANGE).size(0.5),
                    carrier,
                    HydraFx.viewers(service.viewers()));
            service.registerHandle(trailHandle);
        }

        private boolean step() {
            HydraConfig.MissileSettings settings = service.config().getMissile();
            if (carrier == null || !carrier.isValid() || target == null || !target.isOnline()) {
                explode(position.toLocation(carrier.getWorld()));
                return false;
            }
            if (service.currentTick() >= expireTick) {
                explode(carrier.getLocation());
                return false;
            }

            Vector desired = target.getLocation().add(0, 1, 0).toVector().subtract(position).normalize();
            direction.multiply(1 - settings.getTurnRate())
                    .add(desired.multiply(settings.getTurnRate()))
                    .normalize();

            Block block = carrier.getWorld().getBlockAt(
                    position.getBlockX(), position.getBlockY(), position.getBlockZ());
            long launchTick = expireTick - settings.getLifetimeTicks();
            boolean pastLaunchGrace = service.currentTick() > launchTick + 10;
            if (block.getType().isSolid() && pastLaunchGrace) {
                explode(block.getLocation().add(0.5, 1, 0.5));
                return false;
            }
            position.add(direction.clone().multiply(settings.getSpeed()));
            carrier.teleport(position.toLocation(carrier.getWorld()));

            if (position.distanceSquared(target.getLocation().add(0, 1, 0).toVector()) < 2.25) {
                explode(position.toLocation(carrier.getWorld()));
                return false;
            }
            return true;
        }

        private void explode(Location center) {
            HydraConfig.MissileSettings settings = service.config().getMissile();
            HydraFx.explosion(center, settings.getSplashRadius(), service.viewers());
            service.playSound(center, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1.3f);

            if (target.isOnline()
                    && target.getLocation().distanceSquared(center) <= settings.getSplashRadius() * settings.getSplashRadius()) {
                double distance = target.getLocation().distance(center);
                double scaled = settings.getDirectDamage() * (1 - 0.4 * distance / settings.getSplashRadius());
                service.damagePlayer(target, scaled);
            }
            for (Player player : service.alivePlayers()) {
                if (player.equals(target)) continue;
                double distance = player.getLocation().distance(center);
                if (distance <= settings.getSplashRadius()) {
                    service.damagePlayer(player, settings.getSplashDamage());
                }
            }
            cleanup();
        }

        private void cleanup() {
            if (trailHandle != null) {
                try {
                    if (trailHandle.isActive()) trailHandle.stop();
                } catch (Exception ignored) {
                }
            }
            if (carrier != null) {
                carrier.remove();
                carrier = null;
            }
        }

    }

}
