package dev.matswuuu.simulator.alien.galacticboss.hydra;

import gg.cristalix.wada.Wada;
import gg.cristalix.wada.color.palette.Palette;
import gg.cristalix.wada.component.particle.IParticleManager;
import gg.cristalix.wada.component.particle.ParticleHandle;
import gg.cristalix.wada.component.particle.data.ParticleEffect;
import gg.cristalix.wada.component.particle.data.SpawnZone;
import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class HydraFx {

    private static final int BEAM_POINTS = 10;
    private static final int FLASH_POINTS = 12;

    private HydraFx() {
    }

    public static IParticleManager particles() {
        return Wada.get().getParticleManager();
    }

    public static Player[] viewers(Collection<Player> viewers) {
        return viewers.toArray(new Player[0]);
    }

    public static ParticleHandle ring(Location center, double radius, ParticleEffect effect,
                                      int periodTicks, int durationTicks, Collection<Player> viewers) {
        return particles().repeat(effect, center, SpawnZone.circle(radius), 0, periodTicks, durationTicks, viewers(viewers));
    }

    public static ParticleHandle cloud(Location center, double radius, ParticleEffect effect,
                                       int periodTicks, int durationTicks, Collection<Player> viewers) {
        return particles().repeat(effect, center, SpawnZone.sphere(radius), 0, periodTicks, durationTicks, viewers(viewers));
    }

    public static ParticleHandle beamLine(Location from, Location to, ParticleEffect effect,
                                          int periodTicks, int durationTicks, Collection<Player> viewers) {
        return particles().repeat(effect, from, SpawnZone.line(to), 0, periodTicks, durationTicks, viewers(viewers));
    }

    public static void flashBeam(Location from, Location to, ParticleEffect effect, Collection<Player> viewers) {
        Vector delta = to.toVector().subtract(from.toVector());
        Player[] audience = viewers(viewers);
        for (int i = 0; i < FLASH_POINTS; i++) {
            Location point = from.clone().add(delta.clone().multiply((i + 0.5) / FLASH_POINTS));
            particles().spawn(effect, point, 4, audience);
        }
    }

    public static void explosion(Location center, double radius, Collection<Player> viewers) {
        Player[] audience = viewers(viewers);
        particles().spawn(WadaParticle.EXPLOSION, center, 1, audience);
        particles().spawn(WadaParticle.SPARKS.with().color(Palette.ORANGE).size(0.6),
                center, 20, SpawnZone.sphere(radius), audience);
    }

    public static void stopAll(List<ParticleHandle> handles) {
        for (ParticleHandle handle : handles) {
            try {
                if (handle.isActive()) handle.stop();
            } catch (Exception ignored) {
            }
        }
        handles.clear();
    }

    public static double distanceToSegment(Vector point, Vector a, Vector b) {
        Vector ab = b.clone().subtract(a);
        double lengthSquared = ab.lengthSquared();
        if (lengthSquared < 1.0E-6) return point.distance(a);
        double t = Math.clamp(point.clone().subtract(a).dot(ab) / lengthSquared, 0, 1);
        Vector closest = a.clone().add(ab.multiply(t));
        return point.distance(closest);
    }

}
